package com.backend.innfrapulseapi.feature.serverGroup.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ServerGroupUpdateDto(
        @NotNull
        UUID id,
        @NotBlank
        @Size(max = 80)
        String groupCode,
        @NotBlank
        @Size(max = 150)
        String groupName,
        String description,
        Integer enableStatus
) {
}
