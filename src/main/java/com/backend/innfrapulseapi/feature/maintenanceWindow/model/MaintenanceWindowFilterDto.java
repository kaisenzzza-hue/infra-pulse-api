package com.backend.innfrapulseapi.feature.maintenanceWindow.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public record MaintenanceWindowFilterDto(
        UUID serverId,
        UUID groupId,
        Boolean activeOnly,
        List<String> requestFields,
        List<Map<String, String>> sorting
) {
}
