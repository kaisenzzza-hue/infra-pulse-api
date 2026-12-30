package com.backend.innfrapulseapi.feature.systemRole.model;

import com.backend.innfrapulseapi.feature.systemRoleAuthority.model.SystemRoleAuthoritySaveDto;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SystemRoleUpdateDto(
        @NotNull
        UUID systemRoleId,
        String systemRoleCode,
        String roleTitle,
        @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss")
        LocalDateTime activeAt,
        @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss")
        LocalDateTime expireAt,
        Integer enableStatus,
        List<SystemRoleAuthoritySaveDto> systemRoleAuthorities,
        List<UUID> deletedSystemRoleAuthorityIds
) {
}
