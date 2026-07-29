package com.upi.api.dto;

public record AuthResponse(String accessToken, String refreshToken, String userId) {}
