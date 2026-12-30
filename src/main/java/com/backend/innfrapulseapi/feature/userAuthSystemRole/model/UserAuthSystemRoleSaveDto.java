package com.backend.innfrapulseapi.feature.userAuthSystemRole.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UserAuthSystemRoleSaveDto(
        UUID userAuthSystemRoleId,
        UUID systemRoleId
) { }
