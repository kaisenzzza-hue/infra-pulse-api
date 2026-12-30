package com.backend.innfrapulseapi.feature.userAuthLogin.repository;

import com.backend.innfrapulseapi.base.Headers;

import java.util.List;
import java.util.Map;

public interface UserAuthLoginDao {
    List<Map<String, Object>> selectDeviceActiveList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting);
    Integer recordCountDeviceActiveList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting);
}
