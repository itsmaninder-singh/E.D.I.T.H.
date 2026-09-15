package com.upi.simple.dto;

import java.math.BigDecimal;

public record AdminWalletResponse(String walletId, String userEmail, BigDecimal balance,
                                  BigDecimal dailyLimit, String status) {}
