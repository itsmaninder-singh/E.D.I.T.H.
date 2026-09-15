package com.upi.simple.dto;

import java.time.Instant;

public record UserSummaryResponse(String id, String email, String status, String role, Instant createdAt) {}
