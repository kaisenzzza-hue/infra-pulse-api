package com.backend.innfrapulseapi.feature.appSystemAuthorityPlatform.model;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AppSystemAuthorityPlatformDetailDto( @NotNull UUID appSystemAuthorityPlatformId ) {

}
