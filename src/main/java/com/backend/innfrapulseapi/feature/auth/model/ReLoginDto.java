package com.backend.innfrapulseapi.feature.auth.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ReLoginDto(@NotBlank String refreshToken,
                         String sysCode,
                         String roleCode,
                         Boolean onlyExtend) {
}
