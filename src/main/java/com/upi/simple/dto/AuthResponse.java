package com.upi.simple.dto;

public record AuthResponse(String accessToken, String refreshToken, String userId, String signingPrivateKey) {}
