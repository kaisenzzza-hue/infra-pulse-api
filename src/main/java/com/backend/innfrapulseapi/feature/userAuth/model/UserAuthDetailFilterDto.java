package com.backend.innfrapulseapi.feature.userAuth.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UserAuthDetailFilterDto(@NotNull UUID userAuthId) {
}
