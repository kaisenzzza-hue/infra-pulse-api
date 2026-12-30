package com.backend.innfrapulseapi.feature.appSystemModule.repository;

import com.backend.innfrapulseapi.base.Headers;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface AppSystemModuleDao {

//    <<<<<< COMPANY_SYSTEM_MODULE_LIST >>>>>>
    Integer countListing(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting);
    List<Map<String, Object>> listing(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting);

//    <<<<<< COMPANY_SYSTEM_MODULE_DETAIL >>>>>>
    Map<String, Object> selectDetailBySystemRoleId(Headers headers,UUID systemRoleId);

//    <<<<<< COMPANY_SYSTEM_MODULE_SELECTION >>>>>>
    List<Map<String, Object>> selectSelectionBySystemRoleId(Headers headers, UUID systemRoleId, Boolean isCheckedExist);
}
