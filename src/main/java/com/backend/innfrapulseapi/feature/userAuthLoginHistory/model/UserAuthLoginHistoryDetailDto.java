package com.backend.innfrapulseapi.feature.userAuthLoginHistory.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UserAuthLoginHistoryDetailDto( @NotNull UUID userAuthLoginHistoryId ) {

}
