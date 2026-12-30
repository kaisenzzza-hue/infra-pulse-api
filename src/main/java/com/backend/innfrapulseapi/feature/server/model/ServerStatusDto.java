package com.backend.innfrapulseapi.feature.server.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ServerStatusDto(
        @NotNull UUID id,
        @NotNull Boolean enabled
) {
}
