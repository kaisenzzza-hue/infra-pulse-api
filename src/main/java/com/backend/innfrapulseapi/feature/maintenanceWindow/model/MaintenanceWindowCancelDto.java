package com.backend.innfrapulseapi.feature.maintenanceWindow.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record MaintenanceWindowCancelDto(
        @NotNull UUID id
) {
}
