package com.backend.innfrapulseapi.feature.auth.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;

@JsonIgnoreProperties(ignoreUnknown = true)
@Builder
public record LoginDto(String username,
                       String password,
                       String sysCode,
                       String roleCode,
                       Boolean onlyExtend,
                       Double latitude,
                       Double longitude) {
}
