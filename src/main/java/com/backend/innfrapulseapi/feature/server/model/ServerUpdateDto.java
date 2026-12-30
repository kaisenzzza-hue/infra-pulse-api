package com.backend.innfrapulseapi.feature.server.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Map;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ServerUpdateDto(
        @NotNull UUID id,
        UUID groupId,
        UUID templateId,
        @NotBlank @Size(max = 80) String serverCode,
        @NotBlank @Size(max = 150) String serverName,
        @Size(max = 255) String hostname,
        @NotBlank String vpnIp,
        @Min(1) @Max(65535) Integer sshPort,
        @NotBlank @Size(max = 40) String environment,
        @Size(max = 100) String operatingSystem,
        @Size(max = 150) String location,
        @NotBlank @Size(max = 100) String sshUsername,
        @NotBlank @Size(max = 255) String credentialReference,
        @Min(30) Integer collectionIntervalSeconds,
        @Min(1000) Integer connectTimeoutMs,
        @Min(1000) Integer commandTimeoutMs,
        Boolean enabled,
        String ownerTeam,
        Map<String, Object> tags,
        Map<String, Object> inventory,
        Map<String, Object> checkOverrides
) {
}
