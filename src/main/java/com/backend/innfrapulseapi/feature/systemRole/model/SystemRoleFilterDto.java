package com.backend.innfrapulseapi.feature.systemRole.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public record SystemRoleFilterDto(
        String search,
        List<UUID> excludeSystemRoleIds,
        String roleTitle,
        Integer activeStatus,
        Integer enableStatus,
        List<String> systemRoleCodes,
        List<String> requestFields,
        List<Map<String, String>> sorting
) {
}
