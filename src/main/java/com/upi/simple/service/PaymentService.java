package com.upi.simple.service;

import com.upi.simple.entity.Transaction;
import com.upi.simple.entity.UpiId;
import com.upi.simple.entity.Wallet;
import com.upi.simple.exception.AppException;
import com.upi.simple.exception.UpiIdNotFoundException;
import com.upi.simple.repository.TransactionRepository;
import com.upi.simple.repository.UpiIdRepository;
import com.upi.simple.repository.WalletRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    private final ConcurrentHashMap<String, Boolean> idempotencyKeys = new ConcurrentHashMap<>();

    private final UpiIdRepository upiIdRepository;
    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;

    public PaymentService(UpiIdRepository upiIdRepository, WalletRepository walletRepository,
                          TransactionRepository transactionRepository) {
        this.upiIdRepository = upiIdRepository;
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
    }

    public Transaction submit(UUID senderUserId, String receiverVpa, BigDecimal amount, String idempotencyKey) {
        Transaction existing = transactionRepository.findByIdempotencyKey(idempotencyKey).orElse(null);
        if (existing != null) {
            return existing;
        }
        if (idempotencyKeys.putIfAbsent(idempotencyKey, Boolean.TRUE) != null) {
            return transactionRepository.findByIdempotencyKey(idempotencyKey)
                    .orElseThrow(() -> new IllegalStateException("Idempotency key claimed but no transaction found"));
        }

        UpiId senderUpi = upiIdRepository.findFirstByUserIdAndActiveTrue(senderUserId)
                .orElseThrow(() -> new UpiIdNotFoundException("(no active UPI ID for this account)"));
        UpiId receiverUpi = upiIdRepository.findByVpa(receiverVpa)
                .orElseThrow(() -> new UpiIdNotFoundException(receiverVpa));

        Wallet senderWallet = walletRepository.findByUserId(senderUpi.getUserId())
                .orElseThrow(() -> new IllegalStateException("Sender has a UPI ID but no wallet"));
        Wallet receiverWallet = walletRepository.findByUserId(receiverUpi.getUserId())
                .orElseThrow(() -> new IllegalStateException("Receiver has a UPI ID but no wallet"));

        Transaction transaction = new Transaction();
        transaction.setIdempotencyKey(idempotencyKey);
        transaction.setSenderWalletId(senderWallet.getId());
        transaction.setReceiverWalletId(receiverWallet.getId());
        transaction.setAmount(amount);
        transaction.setStatus("PENDING");
        transactionRepository.save(transaction);

        return settle(transaction);
    }

    @Transactional(noRollbackFor = AppException.class)
    public Transaction settle(Transaction transaction) {
        transaction.setStatus("PROCESSING");

        Wallet senderWallet = walletRepository.findById(transaction.getSenderWalletId())
                .orElseThrow(() -> new IllegalStateException("Sender wallet vanished mid-settlement"));
        Wallet receiverWallet = walletRepository.findById(transaction.getReceiverWalletId())
                .orElseThrow(() -> new IllegalStateException("Receiver wallet vanished mid-settlement"));

        try {
            senderWallet.debit(transaction.getAmount());
            receiverWallet.credit(transaction.getAmount());
        } catch (AppException ex) {
            transaction.setStatus("FAILED");
            transaction.setFailureReason(ex.getMessage());
            transactionRepository.save(transaction);
            log.warn("Settlement failed for txn {}: {}", transaction.getId(), ex.getMessage());
            throw ex;
        }

        walletRepository.save(senderWallet);
        walletRepository.save(receiverWallet);
        transaction.setStatus("COMPLETED");
        transaction.setSettledAt(Instant.now());
        Transaction saved = transactionRepository.save(transaction);

        log.info("SETTLED {} from wallet {} to wallet {} (txn={})",
                transaction.getAmount(), senderWallet.getId(), receiverWallet.getId(), transaction.getId());
        return saved;
    }
}
