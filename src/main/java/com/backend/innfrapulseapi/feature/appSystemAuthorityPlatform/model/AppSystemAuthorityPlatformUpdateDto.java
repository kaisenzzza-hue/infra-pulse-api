package com.backend.innfrapulseapi.feature.appSystemAuthorityPlatform.model;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AppSystemAuthorityPlatformUpdateDto(@NotNull UUID appSystemAuthorityPlatformId) {

}
