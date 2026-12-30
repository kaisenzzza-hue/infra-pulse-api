package com.backend.innfrapulseapi.feature.serverGroup.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ServerGroupCreateDto(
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
