package com.upi.simple.dto;

import java.math.BigDecimal;

public record TopUserResponse(String email, BigDecimal totalSent) {}
