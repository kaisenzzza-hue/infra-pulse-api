package com.backend.innfrapulseapi.feature.auditLog.repository;

import com.backend.innfrapulseapi.base.Headers;

import java.util.List;
import java.util.Map;

public interface AuditLogDao {

    Integer countListing(Headers headers, Map<String, Object> filter, List<Map<String, String>> sorting);

    List<Map<String, Object>> getList(Headers headers, Map<String, Object> filter, List<Map<String, String>> sorting);
}
