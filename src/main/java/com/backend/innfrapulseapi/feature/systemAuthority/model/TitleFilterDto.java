package com.backend.innfrapulseapi.feature.systemAuthority.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Ported from monolith base/language/TitleFilterDto.java.
 *
 * @see SaveTitleDto
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TitleFilterDto(
        @NotNull
        UUID parentId
) {
}
