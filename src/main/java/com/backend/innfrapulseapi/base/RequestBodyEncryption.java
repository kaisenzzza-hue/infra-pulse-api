package com.backend.innfrapulseapi.base;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RequestBodyEncryption(
        @NotBlank(message = "ENCRYPTED_DATA_REQUIRED")
        String data
) {
}
