package com.backend.innfrapulseapi.feature.maintenanceWindow.service;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.feature.maintenanceWindow.model.MaintenanceWindow;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface MaintenanceWindowService {

    Map<String, Object> getMaintenanceWindowList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting);

    UUID save(Headers headers, MaintenanceWindow window);

    void cancel(Headers headers, UUID id);
}
