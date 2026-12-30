package com.backend.innfrapulseapi.feature.dashboard.service;

import java.util.Map;

public interface DashboardService {

    Map<String, Object> getOverview();

    Map<String, Object> getHealthSummary();
}
