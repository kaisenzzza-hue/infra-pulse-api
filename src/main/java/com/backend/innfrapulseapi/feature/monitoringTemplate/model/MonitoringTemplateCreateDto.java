package com.backend.innfrapulseapi.feature.monitoringTemplate.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.Map;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record MonitoringTemplateCreateDto(
        @NotBlank
        String code,
        UUID parentId,
        @NotNull
        Map<String, Object> checks
) {
}
