package com.backend.innfrapulseapi.feature.appSystemAuthority.service;

import com.backend.innfrapulseapi.feature.appSystemAuthority.model.AppSystemAuthority;
import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.excel.Column;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface AppSystemAuthorityService {
    List<Map<String, Object>> getAppSystemAuthoritySelectionBySystemRoleId(Headers headers, UUID authId, String sysCode, List<String> authorityCodes, String roleCode, Boolean onlyExtend, Boolean requiredMenu, String platformCode, Boolean isCheckedExist);
    UUID save(Headers headers, AppSystemAuthority appSystemAuthority);
    Map<String, Object> getList(Headers headers, Map<String, Object> filter, List<String> field, List<Map<String, String>> sorting);
    Map<String, Object> getDetailByAppSystemAuthorityId(Headers headers, UUID appSystemAuthorityId);

    Map<String, Object> getListExport(Headers headers, Map<String, Object> filter, List<String> field, List<Map<String, String>> sorting, List<Column> columnData);
}
