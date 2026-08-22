package com.upi.simple.dto;

import java.math.BigDecimal;

public record DailyVolumeResponse(String date, long transactionCount, BigDecimal totalAmount) {}
