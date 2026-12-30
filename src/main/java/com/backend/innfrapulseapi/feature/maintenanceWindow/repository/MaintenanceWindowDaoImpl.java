package com.backend.innfrapulseapi.feature.maintenanceWindow.repository;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.util.AppUtil;
import com.backend.innfrapulseapi.util.SqlUtil;
import lombok.RequiredArgsConstructor;
import org.apache.ibatis.jdbc.SQL;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.*;

@Repository
@RequiredArgsConstructor
public class MaintenanceWindowDaoImpl implements MaintenanceWindowDao {

    private final AppUtil appUtil;
    private final SqlUtil sqlUtil;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public Integer countListing(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {
        String sql = listingSqlStatement(filter, sorting, true).toString();
        return sqlUtil.recordCountAble(sql);
    }

    @Override
    public List<Map<String, Object>> getList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {
        String sql = listingSqlStatement(filter, sorting, false).toString();
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", appUtil.hasColumn(rs, "id"));
            map.put("serverId", appUtil.hasColumn(rs, "server_id"));
            map.put("groupId", appUtil.hasColumn(rs, "group_id"));
            map.put("startsAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "starts_at")));
            map.put("endsAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "ends_at")));
            map.put("reason", appUtil.hasColumn(rs, "reason"));
            map.put("createdBy", appUtil.hasColumn(rs, "created_by"));
            map.put("cancelledAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "cancelled_at")));
            map.put("createdAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "created_at")));
            return map;
        });
    }

    private SQL listingSqlStatement(Map<String, Object> filter, List<Map<String, String>> sorting, boolean isCount) {
        SQL sql = new SQL();
        sql.FROM("maintenance_windows as mw");

        UUID serverId = (UUID) filter.get("serverId");
        UUID groupId = (UUID) filter.get("groupId");
        Boolean activeOnly = (Boolean) filter.get("activeOnly");

        if (serverId != null) {
            sql.WHERE("mw.server_id = " + appUtil.uuidToString(serverId));
        }
        if (groupId != null) {
            sql.WHERE("mw.group_id = " + appUtil.uuidToString(groupId));
        }
        if (Boolean.TRUE.equals(activeOnly)) {
            sql.WHERE("mw.cancelled_at is null and now() >= mw.starts_at and now() < mw.ends_at");
        }

        if (isCount) {
            sql.SELECT("COUNT(mw.id)");
            return sql;
        }
        sql.SELECT("mw.id, mw.server_id, mw.group_id, mw.starts_at, mw.ends_at, mw.reason, mw.created_by, mw.cancelled_at, mw.created_at");
        sqlUtil.orderBy(sql, sorting, "mw.starts_at desc");
        int pageNum = (int) filter.get("pageNum");
        int pageSize = (int) filter.get("pageSize");
        if (pageSize > 0) {
            sql.LIMIT(pageSize);
            sql.OFFSET((pageNum - 1) * pageSize);
        }
        return sql;
    }
}
