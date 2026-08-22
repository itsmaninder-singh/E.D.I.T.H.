package com.upi.simple.dto;

import jakarta.validation.constraints.NotBlank;

public record AddFavoriteContactRequest(@NotBlank String vpa, String nickname) {}
