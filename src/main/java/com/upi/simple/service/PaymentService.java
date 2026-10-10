package com.upi.simple.service;

import com.upi.simple.entity.Transaction;
import com.upi.simple.entity.UpiId;
import com.upi.simple.entity.Wallet;
import com.upi.simple.exception.AppException;
import com.upi.simple.exception.FraudSuspectedException;
import com.upi.simple.exception.SelfPaymentException;
import com.upi.simple.exception.TransactionNotFoundException;
import com.upi.simple.exception.UpiIdNotFoundException;
import com.upi.simple.repository.TransactionRepository;
import com.upi.simple.repository.UpiIdRepository;
import com.upi.simple.repository.WalletRepository;
import com.upi.simple.state.TransactionState;
import com.upi.simple.state.TransactionStateMachine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    private static final int CLAIM_WAIT_RETRIES = 20;
    private static final long CLAIM_WAIT_MILLIS = 50;
    private static final int SETTLE_MAX_RETRIES = 3;
    private static final long SETTLE_RETRY_BASE_MILLIS = 50;

    private final UpiIdRepository upiIdRepository;
    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;
    private final NotificationService notificationService;
    private final FraudDetectionService fraudDetectionService;
    private final AuditService auditService;
    private final TransactionStateMachine stateMachine;
    private final WalletEventService walletEventService;

    public PaymentService(UpiIdRepository upiIdRepository, WalletRepository walletRepository,
                          TransactionRepository transactionRepository, NotificationService notificationService,
                          FraudDetectionService fraudDetectionService, AuditService auditService,
                          TransactionStateMachine stateMachine, WalletEventService walletEventService) {
        this.upiIdRepository = upiIdRepository;
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
        this.notificationService = notificationService;
        this.fraudDetectionService = fraudDetectionService;
        this.auditService = auditService;
        this.stateMachine = stateMachine;
        this.walletEventService = walletEventService;
    }

  
    public Transaction submit(UUID senderUserId, String receiverVpa, BigDecimal amount, String idempotencyKey) {
        Transaction existing = transactionRepository.findByIdempotencyKey(idempotencyKey).orElse(null);
        if (existing != null) {
            return existing;
        }

        UpiId senderUpi = upiIdRepository.findFirstByUserIdAndActiveTrue(senderUserId)
                .orElseThrow(() -> new UpiIdNotFoundException("(no active UPI ID for this account)"));
        UpiId receiverUpi = upiIdRepository.findByVpa(receiverVpa)
                .orElseThrow(() -> new UpiIdNotFoundException(receiverVpa));

        Wallet senderWallet = walletRepository.findByUserId(senderUpi.getUserId())
                .orElseThrow(() -> new IllegalStateException("Sender has a UPI ID but no wallet"));
        Wallet receiverWallet = walletRepository.findByUserId(receiverUpi.getUserId())
                .orElseThrow(() -> new IllegalStateException("Receiver has a UPI ID but no wallet"));

        if (senderWallet.getId().equals(receiverWallet.getId())) {
            throw new SelfPaymentException();
        }

        Transaction transaction = new Transaction();
        transaction.setIdempotencyKey(idempotencyKey);
        transaction.setSenderWalletId(senderWallet.getId());
        transaction.setReceiverWalletId(receiverWallet.getId());
        transaction.setAmount(amount);
        transaction.setStatus(TransactionState.CREATED);

        stateMachine.transition(transaction, TransactionState.SIGNED);
        stateMachine.transition(transaction, TransactionState.ENCRYPTED);
        stateMachine.transition(transaction, TransactionState.RELAYED);
        stateMachine.transition(transaction, TransactionState.RECEIVED);
        stateMachine.transition(transaction, TransactionState.VERIFIED);

        try {
            transactionRepository.saveAndFlush(transaction);
        } catch (DataIntegrityViolationException e) {
            return waitForConcurrentWinner(idempotencyKey);
        }

        return settle(transaction);
    }

    private Transaction waitForConcurrentWinner(String idempotencyKey) {
        for (int attempt = 0; attempt < CLAIM_WAIT_RETRIES; attempt++) {
            Optional<Transaction> found = transactionRepository.findByIdempotencyKey(idempotencyKey);
            if (found.isPresent()) {
                return found.get();
            }
            try {
                Thread.sleep(CLAIM_WAIT_MILLIS);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        throw new IllegalStateException(
                "Idempotency key was claimed by a concurrent request but its transaction row never appeared: "
                        + idempotencyKey);
    }

    public Transaction settle(Transaction transaction) {
        for (int attempt = 0; attempt <= SETTLE_MAX_RETRIES; attempt++) {
            try {
                return settleInternal(transaction);
            } catch (ObjectOptimisticLockingFailureException ex) {
                if (attempt == SETTLE_MAX_RETRIES) {
                    log.error("Settlement failed after {} retries due to optimistic lock contention for txn {}",
                            SETTLE_MAX_RETRIES, transaction.getId());
                    throw ex;
                }
                long delay = SETTLE_RETRY_BASE_MILLIS * (attempt + 1);
                log.warn("Optimistic lock conflict on attempt {} for txn {}, retrying in {}ms",
                        attempt + 1, transaction.getId(), delay);
                try {
                    Thread.sleep(delay);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw ex;
                }
            }
        }
        throw new IllegalStateException("Unreachable");
    }

    @Transactional(noRollbackFor = AppException.class)
    public Transaction settleInternal(Transaction transaction) {
        stateMachine.transition(transaction, TransactionState.SETTLING);

        Wallet senderWallet = walletRepository.findById(transaction.getSenderWalletId())
                .orElseThrow(() -> new IllegalStateException("Sender wallet vanished mid-settlement"));
        Wallet receiverWallet = walletRepository.findById(transaction.getReceiverWalletId())
                .orElseThrow(() -> new IllegalStateException("Receiver wallet vanished mid-settlement"));

        FraudDetectionService.RiskAssessment risk = fraudDetectionService.evaluate(
                senderWallet.getId(), transaction.getAmount(), senderWallet.getDailyLimit());
        if (risk.blocked()) {
            fraudDetectionService.recordAlertAndFreeze(senderWallet.getId(), risk);
            FraudSuspectedException ex = new FraudSuspectedException(String.join(",", risk.triggeredRules()));
            stateMachine.transition(transaction, TransactionState.FAILED);
            transaction.setFailureReason(ex.getMessage());
            transactionRepository.save(transaction);
            notificationService.notifyPaymentFailed(transaction, ex.getMessage());
            throw ex;
        }

        try {
            senderWallet.debit(transaction.getAmount());
            receiverWallet.credit(transaction.getAmount());
        } catch (AppException ex) {
            stateMachine.transition(transaction, TransactionState.FAILED);
            transaction.setFailureReason(ex.getMessage());
            transactionRepository.save(transaction);
            log.warn("Settlement failed for txn {}: {}", transaction.getId(), ex.getMessage());
            notificationService.notifyPaymentFailed(transaction, ex.getMessage());
            throw ex;
        }

        walletRepository.save(senderWallet);
        walletRepository.save(receiverWallet);
        walletEventService.recordDebit(senderWallet.getId(), transaction.getAmount(), senderWallet.getBalance(), transaction.getId());
        walletEventService.recordCredit(receiverWallet.getId(), transaction.getAmount(), receiverWallet.getBalance(), transaction.getId());
        stateMachine.transition(transaction, TransactionState.SUCCESS);
        transaction.setSettledAt(Instant.now());
        Transaction saved = transactionRepository.save(transaction);

        log.info("SETTLED {} from wallet {} to wallet {} (txn={})",
                transaction.getAmount(), senderWallet.getId(), receiverWallet.getId(), transaction.getId());
        notificationService.notifyPaymentSettled(saved, senderWallet, receiverWallet);
        auditService.record(senderWallet.getUserId(), "PAYMENT_SETTLED", "TRANSACTION", saved.getId().toString(),
                "amount=" + saved.getAmount());
        return saved;
    }

    public Transaction reverse(UUID transactionId, UUID adminActorId) {
        for (int attempt = 0; attempt <= SETTLE_MAX_RETRIES; attempt++) {
            try {
                return reverseInternal(transactionId, adminActorId);
            } catch (ObjectOptimisticLockingFailureException ex) {
                if (attempt == SETTLE_MAX_RETRIES) {
                    log.error("Reversal failed after {} retries due to optimistic lock contention for txn {}",
                            SETTLE_MAX_RETRIES, transactionId);
                    throw ex;
                }
                long delay = SETTLE_RETRY_BASE_MILLIS * (attempt + 1);
                log.warn("Optimistic lock conflict on attempt {} for reverse txn {}, retrying in {}ms",
                        attempt + 1, transactionId, delay);
                try {
                    Thread.sleep(delay);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw ex;
                }
            }
        }
        throw new IllegalStateException("Unreachable");
    }

    @Transactional
    public Transaction reverseInternal(UUID transactionId, UUID adminActorId) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new TransactionNotFoundException(transactionId.toString()));

        stateMachine.transition(transaction, TransactionState.REVERSED);

        Wallet senderWallet = walletRepository.findById(transaction.getSenderWalletId())
                .orElseThrow(() -> new IllegalStateException("Sender wallet vanished mid-reversal"));
        Wallet receiverWallet = walletRepository.findById(transaction.getReceiverWalletId())
                .orElseThrow(() -> new IllegalStateException("Receiver wallet vanished mid-reversal"));

        receiverWallet.debit(transaction.getAmount());
        senderWallet.credit(transaction.getAmount());
        walletRepository.save(receiverWallet);
        walletRepository.save(senderWallet);
        walletEventService.recordDebit(receiverWallet.getId(), transaction.getAmount(), receiverWallet.getBalance(), transaction.getId());
        walletEventService.recordCredit(senderWallet.getId(), transaction.getAmount(), senderWallet.getBalance(), transaction.getId());

        Transaction saved = transactionRepository.save(transaction);

        log.info("REVERSED txn {} — {} moved back from wallet {} to wallet {}",
                transactionId, transaction.getAmount(), receiverWallet.getId(), senderWallet.getId());
        auditService.record(adminActorId, "ADMIN_REVERSE_TRANSACTION", "TRANSACTION", transactionId.toString(),
                "amount=" + transaction.getAmount());
        return saved;
    }
}
