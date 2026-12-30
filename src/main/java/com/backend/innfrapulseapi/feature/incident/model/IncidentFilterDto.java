package com.backend.innfrapulseapi.feature.incident.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public record IncidentFilterDto(
        String search,
        UUID serverId,
        String severity,
        String status,
        List<String> requestFields,
        List<Map<String, String>> sorting
) {
}
