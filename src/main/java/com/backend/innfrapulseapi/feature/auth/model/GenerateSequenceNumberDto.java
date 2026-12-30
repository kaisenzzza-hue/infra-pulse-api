package com.backend.innfrapulseapi.feature.auth.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GenerateSequenceNumberDto(
        @NotBlank
        String moduleCode) {}
