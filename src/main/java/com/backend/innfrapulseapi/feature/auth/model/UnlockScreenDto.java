package com.backend.innfrapulseapi.feature.auth.model;

import jakarta.validation.constraints.NotBlank;

public record UnlockScreenDto(
        @NotBlank String password
) {
}
