package com.backend.innfrapulseapi.feature.appSystemAuthority.model;

import com.backend.innfrapulseapi.feature.appSystemAuthorityPlatform.model.AppSystemAuthorityPlatformSaveDto;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AppSystemAuthorityUpdateDto(
        @NotNull
        UUID appSystemAuthorityId,
        String authorityTitle,
        @NotNull
        @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss")
        LocalDateTime activeAt,
        @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss")
        LocalDateTime expireAt,
        Integer enableStatus,
        List<AppSystemAuthorityPlatformSaveDto> appSystemAuthorityPlatforms,
        List<UUID> deletedAppSystemAuthorityPlatformIds

){}
