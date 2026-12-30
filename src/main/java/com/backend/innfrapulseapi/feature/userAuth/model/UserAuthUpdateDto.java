package com.backend.innfrapulseapi.feature.userAuth.model;

import com.backend.innfrapulseapi.feature.userAuthSystemRole.model.UserAuthSystemRoleSaveDto;
import com.backend.innfrapulseapi.feature.userAuthSystemRoleAuthorityExtend.model.UserAuthSystemRoleAuthorityExtendSaveDto;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UserAuthUpdateDto(
        @NotNull
        UUID userAuthId,
        @NotNull
        UUID userPositionId,
        @NotNull
        UUID userDepartmentId,
        String staffId,
        @NotBlank
        String firstName,
        @NotBlank
        String lastName,
        @NotBlank
        String fullName,
        @NotBlank
        String gender,
        @NotBlank
        String contactPhone,
        String tlChatSecretId,
        UUID profileImageId,
        @NotBlank
        String username,
        @NotBlank
        String password,
        String authPassword,
        Integer forceChangePassword,
        Integer allowChangePassword,
        Integer passwordNeverExpire,
        Integer passwordExpireInSecond,
        Integer enableStatus,
        @NotNull
        @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss")
        LocalDateTime operationActiveAt,
        @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss")
        LocalDateTime operationExpireAt,
        @NotNull
        @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss")
        LocalDateTime activeAt,
        @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss")
        LocalDateTime expireAt,
        List<UserAuthSystemRoleSaveDto> userAuthSystemRoles,
        List<UUID> deletedUserAuthSystemRoleIds,
        List<UserAuthSystemRoleAuthorityExtendSaveDto> userAuthSystemRoleAuthorityExtends,
        List<UUID> deletedUserAuthSystemRoleExtendIds
) { }
