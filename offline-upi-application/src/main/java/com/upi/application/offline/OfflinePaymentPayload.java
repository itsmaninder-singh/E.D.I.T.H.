package com.upi.application.offline;

import java.math.BigDecimal;

public record OfflinePaymentPayload(
        String senderVpa,
        String receiverVpa,
        BigDecimal amount,
        String nonce,
        Long signedAt
) {}
