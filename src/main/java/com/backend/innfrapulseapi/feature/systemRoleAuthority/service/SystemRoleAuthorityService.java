package com.backend.innfrapulseapi.feature.systemRoleAuthority.service;

import com.backend.innfrapulseapi.feature.systemRoleAuthority.model.SystemRoleAuthority;
import com.backend.innfrapulseapi.base.Headers;

import java.util.List;
import java.util.UUID;

public interface SystemRoleAuthorityService {
    void saveAll(Headers headers, List<SystemRoleAuthority> systemRoleAuthorities, List<UUID> deletedSystemRoleAuthorityIds);
}
