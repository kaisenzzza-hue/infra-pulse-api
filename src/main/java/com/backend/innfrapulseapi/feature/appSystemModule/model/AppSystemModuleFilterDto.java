package com.backend.innfrapulseapi.feature.appSystemModule.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public record AppSystemModuleFilterDto (
        String search,
        Integer showAuthorityStatus,
        List<String> systemModuleCodes,
        String moduleTitle,
        Integer activeStatus,
        Integer enableStatus,
        List<UUID> excludeAppSystemModuleIds,
        List<String> requestFields,
        List<Map<String, String>> sorting
) {
}
