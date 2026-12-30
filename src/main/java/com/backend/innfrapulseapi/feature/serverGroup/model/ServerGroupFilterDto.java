package com.backend.innfrapulseapi.feature.serverGroup.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public record ServerGroupFilterDto(
        String search,
        List<UUID> excludeServerGroupIds,
        String groupCode,
        String groupName,
        Integer enableStatus,
        List<String> requestFields,
        List<Map<String, String>> sorting
) {
}
