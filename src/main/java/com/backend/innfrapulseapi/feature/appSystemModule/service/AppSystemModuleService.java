package com.backend.innfrapulseapi.feature.appSystemModule.service;

import com.backend.innfrapulseapi.base.Headers;

import java.util.List;
import java.util.Map;

public interface AppSystemModuleService {

//    <<<<<< COMPANY_SYSTEM_ROLE_LIST >>>>>>
    Map<String, Object> getAppSystemModuleList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting);
}