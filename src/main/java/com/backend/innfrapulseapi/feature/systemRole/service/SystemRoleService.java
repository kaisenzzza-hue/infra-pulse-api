package com.backend.innfrapulseapi.feature.systemRole.service;

import com.backend.innfrapulseapi.feature.systemRole.model.SystemRole;
import com.backend.innfrapulseapi.base.Headers;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface SystemRoleService {
    Map<String, Object> getSystemRoleList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting);
    UUID save(Headers headers, SystemRole systemRole);
    Map<String, Object> getDetailBySystemRoleId(Headers headers, UUID SystemRoleId);
}
