package com.backend.innfrapulseapi.feature.alertRule.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;

import java.util.List;
import java.util.Map;

@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public record AlertRuleFilterDto(
        String search,
        String severity,
        Boolean enabled,
        List<String> requestFields,
        List<Map<String, String>> sorting
) {
}
