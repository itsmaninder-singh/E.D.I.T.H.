package com.upi.simple.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record OfflinePacketRequest(
        @NotBlank String packetId,
        @Min(0) int ttl,
        @NotNull Long createdAt,
        @NotBlank String ciphertext,
        String recipientSeal
) {
    public OfflinePacketRequest(String packetId, int ttl, Long createdAt, String ciphertext) {
        this(packetId, ttl, createdAt, ciphertext, null);
    }
}
