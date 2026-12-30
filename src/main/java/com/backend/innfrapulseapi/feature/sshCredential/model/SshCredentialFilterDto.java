package com.backend.innfrapulseapi.feature.sshCredential.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;

import java.util.List;
import java.util.Map;

@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public record SshCredentialFilterDto(
        String search,
        String authType,
        Boolean enabled,
        List<String> requestFields,
        List<Map<String, String>> sorting
) {
}
