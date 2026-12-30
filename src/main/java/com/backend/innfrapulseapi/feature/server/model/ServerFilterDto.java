package com.backend.innfrapulseapi.feature.server.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public record ServerFilterDto(
        String search,
        UUID groupId,
        String environment,
        String status,
        Boolean enabled,
        List<UUID> excludeServerIds,
        List<String> requestFields,
        List<Map<String, String>> sorting
) {
}
