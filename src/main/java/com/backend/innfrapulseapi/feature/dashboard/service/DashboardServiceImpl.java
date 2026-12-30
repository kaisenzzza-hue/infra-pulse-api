package com.backend.innfrapulseapi.feature.dashboard.service;

import com.backend.innfrapulseapi.feature.dashboard.repository.DashboardDao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final DashboardDao dashboardDao;

    @Override
    public Map<String, Object> getOverview() {
        return dashboardDao.getOverview();
    }

    @Override
    public Map<String, Object> getHealthSummary() {
        return dashboardDao.getHealthSummary();
    }
}
