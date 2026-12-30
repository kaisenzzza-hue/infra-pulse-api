package com.backend.innfrapulseapi.feature.incident.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record IncidentActionDto(
        @NotNull UUID id,
        Long version,
        String assignedTo,
        String rootCause,
        String note
) {
}
