package com.backend.innfrapulseapi.feature.systemRole.model;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SystemRoleDetailFilterDto(@NotNull UUID systemRoleId) {
}
