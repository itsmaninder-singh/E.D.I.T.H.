package com.upi.domain.transaction;

import com.upi.domain.common.Money;
import com.upi.domain.exception.InvalidTransactionStateException;

import java.time.Instant;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.upi.domain.transaction.TransactionStatus.*;

public class Transaction {

    private static final Map<TransactionStatus, Set<TransactionStatus>> ALLOWED_TRANSITIONS =
            new EnumMap<>(TransactionStatus.class);
    static {
        ALLOWED_TRANSITIONS.put(PENDING, EnumSet.of(PROCESSING, QUEUED, CANCELLED, EXPIRED));
        ALLOWED_TRANSITIONS.put(QUEUED, EnumSet.of(PROCESSING, CANCELLED, EXPIRED));
        ALLOWED_TRANSITIONS.put(PROCESSING, EnumSet.of(COMPLETED, FAILED, SETTLEMENT_PENDING));
        ALLOWED_TRANSITIONS.put(SETTLEMENT_PENDING, EnumSet.of(COMPLETED, FAILED));
        ALLOWED_TRANSITIONS.put(COMPLETED, EnumSet.of(REVERSED, REFUNDED));

    }

    private final UUID id;
    private final String idempotencyKey;
    private final UUID senderWalletId;
    private final UUID receiverWalletId;
    private final Money amount;
    private TransactionStatus status;
    private String failureReason;
    private final Instant createdAt;
    private Instant settledAt;

    private Transaction(UUID id, String idempotencyKey, UUID senderWalletId, UUID receiverWalletId,
                        Money amount, TransactionStatus status, String failureReason,
                        Instant createdAt, Instant settledAt) {
        this.id = id;
        this.idempotencyKey = idempotencyKey;
        this.senderWalletId = senderWalletId;
        this.receiverWalletId = receiverWalletId;
        this.amount = amount;
        this.status = status;
        this.failureReason = failureReason;
        this.createdAt = createdAt;
        this.settledAt = settledAt;
    }

    public static Transaction initiate(String idempotencyKey, UUID senderWalletId,
                                       UUID receiverWalletId, Money amount) {
        if (amount.isNegativeOrZero()) {
            throw new IllegalArgumentException("Transaction amount must be positive");
        }
        if (senderWalletId.equals(receiverWalletId)) {
            throw new IllegalArgumentException("Sender and receiver wallet cannot be the same");
        }
        return new Transaction(UUID.randomUUID(), idempotencyKey, senderWalletId, receiverWalletId,
                amount, PENDING, null, Instant.now(), null);
    }

    public static Transaction reconstitute(UUID id, String idempotencyKey, UUID senderWalletId,
                                           UUID receiverWalletId, Money amount, TransactionStatus status,
                                           String failureReason, Instant createdAt, Instant settledAt) {
        return new Transaction(id, idempotencyKey, senderWalletId, receiverWalletId, amount,
                status, failureReason, createdAt, settledAt);
    }

    public void transitionTo(TransactionStatus next) {
        Set<TransactionStatus> allowed = ALLOWED_TRANSITIONS.getOrDefault(status, Set.of());
        if (!allowed.contains(next)) {
            throw new InvalidTransactionStateException(id.toString(), status.name(), next.name());
        }
        this.status = next;
        if (next == COMPLETED) {
            this.settledAt = Instant.now();
        }
    }

    public void markFailed(String reason) {
        transitionTo(FAILED);
        this.failureReason = reason;
    }

    public UUID getId() { return id; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public UUID getSenderWalletId() { return senderWalletId; }
    public UUID getReceiverWalletId() { return receiverWalletId; }
    public Money getAmount() { return amount; }
    public TransactionStatus getStatus() { return status; }
    public String getFailureReason() { return failureReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getSettledAt() { return settledAt; }
}
