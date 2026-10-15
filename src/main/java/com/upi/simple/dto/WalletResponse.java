package com.upi.simple.dto;

import java.math.BigDecimal;

public record WalletResponse(
        String walletId, BigDecimal balance, BigDecimal dailyLimit,
        BigDecimal spentToday, String status,
        BigDecimal offlineQuota, BigDecimal offlineSpent
) {}
