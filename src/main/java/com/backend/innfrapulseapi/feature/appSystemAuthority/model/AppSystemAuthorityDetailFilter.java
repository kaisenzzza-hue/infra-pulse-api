package com.backend.innfrapulseapi.feature.appSystemAuthority.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AppSystemAuthorityDetailFilter(@NotNull UUID appSystemAuthorityId) {
}
