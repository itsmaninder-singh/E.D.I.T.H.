package com.upi.simple.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtUtil {

    private final SecretKey key;
    private final long accessTtlSeconds;
    private final long refreshTtlSeconds;

    public JwtUtil(@Value("${upi.jwt.secret}") String secret,
                   @Value("${upi.jwt.access-ttl-seconds:900}") long accessTtlSeconds,
                   @Value("${upi.jwt.refresh-ttl-seconds:604800}") long refreshTtlSeconds) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTtlSeconds = accessTtlSeconds;
        this.refreshTtlSeconds = refreshTtlSeconds;
    }

    public String generateAccessToken(UUID userId, String email, String role) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(userId.toString())
                .claim("email", email)
                .claim("role", role)
                .claim("typ", "access")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(accessTtlSeconds)))
                .signWith(key)
                .compact();
    }

    public String generateRefreshToken(UUID userId) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(userId.toString())
                .claim("typ", "refresh")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(refreshTtlSeconds)))
                .signWith(key)
                .compact();
    }

    public UUID validateAndExtractUserId(String token) {
        return parseClaims(token).map(Claims::getSubject).map(UUID::fromString).orElseThrow(
                () -> new InvalidTokenException("Invalid or expired token"));
    }

    public String extractRole(String token) {
        return parseClaims(token).map(c -> c.get("role", String.class)).orElse("USER");
    }

    public UUID validateRefreshTokenAndExtractUserId(String token) {
        Claims claims = parseClaims(token).orElseThrow(
                () -> new InvalidTokenException("Invalid or expired refresh token"));
        if (!"refresh".equals(claims.get("typ", String.class))) {
            throw new InvalidTokenException("This is not a refresh token");
        }
        return UUID.fromString(claims.getSubject());
    }

    private java.util.Optional<Claims> parseClaims(String token) {
        try {
            return java.util.Optional.of(Jwts.parser().verifyWith(key).build()
                    .parseSignedClaims(token).getPayload());
        } catch (JwtException | IllegalArgumentException e) {
            return java.util.Optional.empty();
        }
    }

    public static class InvalidTokenException extends RuntimeException {
        public InvalidTokenException(String message) { super(message); }
    }
}
