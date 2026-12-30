package com.backend.innfrapulseapi.feature.monitoringTemplate.service;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.feature.monitoringTemplate.model.MonitoringTemplate;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface MonitoringTemplateService {

    Map<String, Object> getTemplateList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting);

    Map<String, Object> getDetailByTemplateId(Headers headers, UUID id);

    UUID save(Headers headers, MonitoringTemplate template);
}
