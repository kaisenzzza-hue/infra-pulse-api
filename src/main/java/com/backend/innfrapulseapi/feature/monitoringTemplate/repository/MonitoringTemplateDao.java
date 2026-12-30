package com.backend.innfrapulseapi.feature.monitoringTemplate.repository;

import com.backend.innfrapulseapi.base.Headers;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface MonitoringTemplateDao {

    Integer countListing(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting);

    List<Map<String, Object>> getList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting);

    Map<String, Object> getDetailByTemplateId(Headers headers, UUID id, Boolean isCheckedExist);
}
