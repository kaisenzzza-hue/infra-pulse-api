package com.backend.innfrapulseapi.feature.appSystemAuthority.repository;

import com.backend.innfrapulseapi.base.Headers;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface AppSystemAuthorityDao {
    List<Map<String, Object>> getCompanySystemAuthorities(Headers headers, UUID authId, String sysCode, List<String> authorityCodes, String roleCode, Boolean onlyExtend, Boolean requiredMenu, String platformCode, Boolean isCheckedExist);
    List<Map<String, Object>> getSelectionBySystemRoleIdAndAppSystemModuleId(Headers headers, UUID systemRoleId, UUID appSystemModuleId, Boolean isCheckedExist);
    List<Map<String, Object>> getSelectionByAppSystemModuleId(Headers headers, UUID appSystemModuleId, Boolean isCheckedExist);
    Integer countListing(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting);
    List<Map<String, Object>> getList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting);
    Map<String, Object> getDetailByAppSystemAuthorityId(Headers headers, UUID appSystemAuthorityId);
    List<Map<String, Object>> export(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting);
}
