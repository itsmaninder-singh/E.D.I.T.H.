package com.upi.application.auth.ports;

import java.util.UUID;

public interface TokenProviderPort {
    String generateAccessToken(UUID userId, String email);
    String generateRefreshToken(UUID userId);
    UUID validateAndExtractUserId(String token);
}
