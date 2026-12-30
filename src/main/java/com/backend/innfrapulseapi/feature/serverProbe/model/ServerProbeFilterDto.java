package com.backend.innfrapulseapi.feature.serverProbe.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public record ServerProbeFilterDto(
        String search,
        UUID serverId,
        String probeType,
        Boolean enabled,
        List<String> requestFields,
        List<Map<String, String>> sorting
) {
}
