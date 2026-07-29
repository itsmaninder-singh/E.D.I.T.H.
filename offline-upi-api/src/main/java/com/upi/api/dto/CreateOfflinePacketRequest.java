package com.upi.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreateOfflinePacketRequest(
        @NotBlank String senderVpa,
        @NotBlank String receiverVpa,
        @NotNull @DecimalMin(value = "0.01", message = "amount must be greater than zero") BigDecimal amount,
        Integer ttl,
        String startDevice
) {}
