package com.upi.simple.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record TransactionHistoryItemResponse(
        String id,
        String direction,
        String counterpartyVpa,
        BigDecimal amount,
        String status,
        String failureReason,
        Instant createdAt,
        Instant settledAt
) {}
