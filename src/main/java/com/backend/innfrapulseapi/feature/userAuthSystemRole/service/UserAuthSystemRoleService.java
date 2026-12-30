package com.backend.innfrapulseapi.feature.userAuthSystemRole.service;

import com.backend.innfrapulseapi.feature.userAuthSystemRole.model.UserAuthSystemRole;
import com.backend.innfrapulseapi.base.Headers;

import java.util.List;
import java.util.UUID;

public interface UserAuthSystemRoleService {

    void saveAll(Headers headers, List<UserAuthSystemRole> userAuthSystemRoles, List<UUID> deletedUserAuthSystemRoleIds);
}
