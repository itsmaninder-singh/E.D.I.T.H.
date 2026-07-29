package com.upi.application.payment;

import com.upi.application.payment.ports.IdempotencyKeyPort;
import com.upi.domain.common.Money;
import com.upi.domain.exception.DomainException;
import com.upi.domain.exception.UpiIdNotFoundException;
import com.upi.domain.ports.out.TransactionRepositoryPort;
import com.upi.domain.ports.out.UpiIdRepositoryPort;
import com.upi.domain.ports.out.WalletRepositoryPort;
import com.upi.domain.transaction.Transaction;
import com.upi.domain.upi.UpiId;
import com.upi.domain.wallet.Wallet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class SubmitPaymentService {

    private static final Logger log = LoggerFactory.getLogger(SubmitPaymentService.class);

    private final IdempotencyKeyPort idempotencyKeyPort;
    private final UpiIdRepositoryPort upiIdRepository;
    private final WalletRepositoryPort walletRepository;
    private final TransactionRepositoryPort transactionRepository;
    private final SettlementService settlementService;

    public SubmitPaymentService(IdempotencyKeyPort idempotencyKeyPort,
                                UpiIdRepositoryPort upiIdRepository,
                                WalletRepositoryPort walletRepository,
                                TransactionRepositoryPort transactionRepository,
                                SettlementService settlementService) {
        this.idempotencyKeyPort = idempotencyKeyPort;
        this.upiIdRepository = upiIdRepository;
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
        this.settlementService = settlementService;
    }

    public Transaction submit(UUID senderUserId, String receiverVpa, Money amount, String idempotencyKey) {

        Transaction existing = transactionRepository.findByIdempotencyKey(idempotencyKey).orElse(null);
        if (existing != null) {
            log.info("Idempotent replay of key {} — returning existing transaction {}",
                    idempotencyKey, existing.getId());
            return existing;
        }
        if (!idempotencyKeyPort.claim(idempotencyKey)) {

            return transactionRepository.findByIdempotencyKey(idempotencyKey)
                    .orElseThrow(() -> new IllegalStateException(
                            "Idempotency key claimed but no transaction found — should not happen: " + idempotencyKey));
        }

        UpiId senderVpaRecord = upiIdRepository.findFirstActiveByUserId(senderUserId)
                .orElseThrow(() -> new UpiIdNotFoundException("(no active UPI ID for this account)"));
        UpiId receiverVpaRecord = upiIdRepository.findByVpa(receiverVpa)
                .orElseThrow(() -> new UpiIdNotFoundException(receiverVpa));

        Wallet senderWallet = walletRepository.findByUserId(senderVpaRecord.getUserId())
                .orElseThrow(() -> new IllegalStateException("Sender has a UPI ID but no wallet"));
        Wallet receiverWallet = walletRepository.findByUserId(receiverVpaRecord.getUserId())
                .orElseThrow(() -> new IllegalStateException("Receiver has a UPI ID but no wallet"));

        Transaction transaction = Transaction.initiate(
                idempotencyKey, senderWallet.getId(), receiverWallet.getId(), amount);
        transactionRepository.save(transaction);

        try {
            return settlementService.settle(transaction);
        } catch (DomainException ex) {

            throw ex;
        }
    }
}
