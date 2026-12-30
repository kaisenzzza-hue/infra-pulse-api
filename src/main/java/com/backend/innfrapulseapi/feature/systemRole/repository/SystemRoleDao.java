package com.backend.innfrapulseapi.feature.systemRole.repository;

import com.backend.innfrapulseapi.base.Headers;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface SystemRoleDao {

    Map<String, Object> getSelectionListBySystemRoleId(Headers headers, UUID systemRoleId, Boolean isCheckedExist);
    Integer countListing(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting);
    List<Map<String, Object>> getList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting);
    Map<String, Object> getDetailBySystemRoleId(Headers headers, UUID systemRoleId, Boolean isCheckedExist);
}
