package com.backend.innfrapulseapi.feature.alertRule.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AlertRuleUpdateDto(
        @NotNull UUID id,
        @NotBlank @Size(max = 100) String ruleCode,
        @NotBlank @Size(max = 150) String ruleName,
        @NotBlank @Size(max = 150) String metricName,
        @NotBlank @Pattern(regexp = "GT|GTE|LT|LTE|EQ|NE") String operator,
        @NotNull BigDecimal threshold,
        @Min(0) Integer durationSeconds,
        @NotBlank @Pattern(regexp = "INFO|WARNING|CRITICAL") String severity,
        Map<String, Object> scope,
        Boolean enabled,
        String description
) {
}
