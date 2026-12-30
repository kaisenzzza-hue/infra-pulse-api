package com.backend.innfrapulseapi.feature.monitoringTemplate.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;

import java.util.List;
import java.util.Map;

@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public record MonitoringTemplateFilterDto(
        String search,
        String code,
        List<String> requestFields,
        List<Map<String, String>> sorting
) {
}
