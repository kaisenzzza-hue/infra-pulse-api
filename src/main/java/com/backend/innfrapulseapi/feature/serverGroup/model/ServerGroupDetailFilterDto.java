package com.backend.innfrapulseapi.feature.serverGroup.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ServerGroupDetailFilterDto(
        @NotNull
        UUID id
) {
}
