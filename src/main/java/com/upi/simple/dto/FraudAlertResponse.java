package com.upi.simple.dto;

import java.time.Instant;

public record FraudAlertResponse(
        String id, String walletId, String ruleTriggered, int riskScore, boolean resolved, Instant createdAt
) {}
