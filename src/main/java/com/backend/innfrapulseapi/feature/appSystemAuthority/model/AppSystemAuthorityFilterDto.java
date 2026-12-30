package com.backend.innfrapulseapi.feature.appSystemAuthority.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public record AppSystemAuthorityFilterDto(String search,
                                              List<UUID> excludeAppSystemAuthorityIds,
                                              List<UUID> appSystemModuleIds,
                                              List<String> systemAuthorityCodes,
                                              String authorityTitle,
                                              Integer activeStatus,
                                              Integer enableStatus,
                                              List<String> requestFields,
                                              List<Map<String, String>> sorting) {
}
