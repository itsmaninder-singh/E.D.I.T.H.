package com.upi.simple.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record WalletEventResponse(
        String id, String eventType, BigDecimal amount, BigDecimal balanceAfter,
        String transactionId, Instant occurredAt
) {}
