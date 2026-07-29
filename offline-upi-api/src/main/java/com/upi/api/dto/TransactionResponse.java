package com.upi.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record TransactionResponse(
        String id,
        String status,
        BigDecimal amount,
        String failureReason,
        Instant createdAt,
        Instant settledAt
) {}
