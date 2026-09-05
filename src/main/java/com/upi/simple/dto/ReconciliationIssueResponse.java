package com.upi.simple.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record ReconciliationIssueResponse(
        String id, String walletId, BigDecimal expectedBalance, BigDecimal actualBalance,
        BigDecimal discrepancy, boolean resolved, Instant detectedAt
) {}
