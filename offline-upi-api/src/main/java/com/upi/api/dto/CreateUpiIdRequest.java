package com.upi.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CreateUpiIdRequest(
        @NotBlank
        @Pattern(regexp = "^[a-zA-Z0-9.\\-_]{2,256}@[a-zA-Z][a-zA-Z0-9]{2,64}$",
                 message = "vpa must look like name@bank")
        String vpa
) {}
