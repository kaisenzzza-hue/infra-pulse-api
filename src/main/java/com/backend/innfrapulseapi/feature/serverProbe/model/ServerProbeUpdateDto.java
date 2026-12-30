package com.backend.innfrapulseapi.feature.serverProbe.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Map;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ServerProbeUpdateDto(
        @NotNull UUID id,
        @NotNull UUID serverId,
        @NotBlank @Size(max = 100) String probeCode,
        @NotBlank @Pattern(regexp = "HTTP|HTTPS|TCP|DNS|TLS|ICMP") String probeType,
        @NotBlank @Size(max = 500) String target,
        @Min(10) Integer intervalSeconds,
        @Min(500) Integer timeoutMs,
        Boolean enabled,
        Map<String, Object> expectations
) {
}
