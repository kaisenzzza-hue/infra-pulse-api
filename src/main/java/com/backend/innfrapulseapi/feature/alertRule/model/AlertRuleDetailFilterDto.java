package com.backend.innfrapulseapi.feature.alertRule.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AlertRuleDetailFilterDto(
        @NotNull UUID id
) {
}
