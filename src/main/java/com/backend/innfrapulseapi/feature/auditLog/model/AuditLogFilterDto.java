package com.backend.innfrapulseapi.feature.auditLog.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;

import java.util.List;
import java.util.Map;

@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public record AuditLogFilterDto(
        String search,
        String actor,
        String action,
        String resourceType,
        String resourceId,
        List<Map<String, String>> sorting
) {
}
