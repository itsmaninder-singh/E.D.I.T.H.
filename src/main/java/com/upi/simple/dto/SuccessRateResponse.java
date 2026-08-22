package com.upi.simple.dto;

public record SuccessRateResponse(long completedCount, long failedCount, double successRatePercent) {}
