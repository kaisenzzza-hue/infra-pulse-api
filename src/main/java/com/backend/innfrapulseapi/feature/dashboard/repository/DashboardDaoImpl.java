package com.backend.innfrapulseapi.feature.dashboard.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class DashboardDaoImpl implements DashboardDao {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public Map<String, Object> getOverview() {
        Map<String, Object> result = new LinkedHashMap<>();

        Long totalServers = jdbcTemplate.queryForObject(
                "select count(*) from servers where deleted_status = 0", Long.class);
        Long enabledServers = jdbcTemplate.queryForObject(
                "select count(*) from servers where deleted_status = 0 and enabled = true", Long.class);
        Long openIncidents = jdbcTemplate.queryForObject(
                "select count(*) from incidents where status in ('OPEN', 'ACKNOWLEDGED', 'INVESTIGATING')", Long.class);
        Long activeMaintenance = jdbcTemplate.queryForObject(
                "select count(*) from maintenance_windows where cancelled_at is null and now() >= starts_at and now() < ends_at", Long.class);

        result.put("totalServers", totalServers != null ? totalServers : 0L);
        result.put("enabledServers", enabledServers != null ? enabledServers : 0L);
        result.put("openIncidents", openIncidents != null ? openIncidents : 0L);
        result.put("activeMaintenanceWindows", activeMaintenance != null ? activeMaintenance : 0L);
        result.put("statusCounts", getHealthSummary());
        return result;
    }

    @Override
    public Map<String, Object> getHealthSummary() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "select status, count(*) as cnt from servers where deleted_status = 0 group by status");
        Map<String, Object> counts = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            counts.put(String.valueOf(row.get("status")), row.get("cnt"));
        }
        return counts;
    }
}
