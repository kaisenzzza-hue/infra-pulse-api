package com.backend.innfrapulseapi.feature.appSystemAuthorityPlatform.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;

import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
@Builder
public record AppSystemAuthorityPlatformFilterDto(
                String search,
                List<String> appSystemAuthorityPlatformCodes,
                Integer activeStatus,
                Integer enableStatus,
                Integer operationStatus,
                List<String> requestFields,
                List<Map<String, String>> sorting) {

}
