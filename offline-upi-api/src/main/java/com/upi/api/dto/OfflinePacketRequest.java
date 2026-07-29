package com.upi.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record OfflinePacketRequest(
        @NotBlank String packetId,
        @Min(0) int ttl,
        @NotNull Long createdAt,
        @NotBlank String ciphertext
) {}
