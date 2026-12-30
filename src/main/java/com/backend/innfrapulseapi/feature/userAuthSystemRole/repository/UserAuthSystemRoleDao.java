package com.backend.innfrapulseapi.feature.userAuthSystemRole.repository;

import com.backend.innfrapulseapi.base.Headers;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface UserAuthSystemRoleDao {
    List<Map<String, Object>> getListByUserAuthId(Headers headers, UUID userAuthId, Boolean isCheckedExist);

}
