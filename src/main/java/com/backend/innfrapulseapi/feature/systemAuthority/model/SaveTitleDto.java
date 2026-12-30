package com.backend.innfrapulseapi.feature.systemAuthority.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

/**
 * Ported from monolith base/language/SaveTitleDto.java.
 *
 * The monolith DTO lived in the shared base/language package which is not part of the
 * identity-service port, so it is hosted by the systemAuthority feature package and shared
 * by every feature that exposes the translation title endpoints.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record SaveTitleDto(
        @NotNull
        UUID parentId,
        List<TitleDto> languages
) {
}
