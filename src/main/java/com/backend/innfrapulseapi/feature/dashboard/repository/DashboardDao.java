package com.backend.innfrapulseapi.feature.dashboard.repository;

import java.util.Map;

public interface DashboardDao {

    Map<String, Object> getOverview();

    Map<String, Object> getHealthSummary();
}
