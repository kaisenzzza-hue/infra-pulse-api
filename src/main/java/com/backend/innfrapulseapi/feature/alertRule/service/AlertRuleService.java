package com.backend.innfrapulseapi.feature.alertRule.service;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.feature.alertRule.model.AlertRule;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface AlertRuleService {

    Map<String, Object> getAlertRuleList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting);

    Map<String, Object> getDetailByAlertRuleId(Headers headers, UUID id);

    UUID save(Headers headers, AlertRule rule);

    void updateStatus(Headers headers, UUID id, boolean enabled);
}
