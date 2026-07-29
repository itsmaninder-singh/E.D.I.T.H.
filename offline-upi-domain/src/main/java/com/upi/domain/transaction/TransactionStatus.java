package com.upi.domain.transaction;

public enum TransactionStatus {
    PENDING,
    QUEUED,
    PROCESSING,
    COMPLETED,
    FAILED,
    EXPIRED,
    CANCELLED,
    REVERSED,
    REFUNDED,
    SETTLEMENT_PENDING
}
