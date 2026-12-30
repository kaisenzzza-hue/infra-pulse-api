package com.backend.innfrapulseapi.feature.maintenanceWindow.repository;

import com.backend.innfrapulseapi.base.Headers;

import java.util.List;
import java.util.Map;

public interface MaintenanceWindowDao {

    Integer countListing(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting);

    List<Map<String, Object>> getList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting);
}
