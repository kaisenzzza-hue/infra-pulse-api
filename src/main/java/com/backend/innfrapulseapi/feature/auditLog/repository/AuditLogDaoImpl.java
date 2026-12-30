package com.backend.innfrapulseapi.feature.auditLog.repository;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.util.AppUtil;
import com.backend.innfrapulseapi.util.JsonUtil;
import com.backend.innfrapulseapi.util.SqlUtil;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.apache.ibatis.jdbc.SQL;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.*;

@Repository
@RequiredArgsConstructor
public class AuditLogDaoImpl implements AuditLogDao {

    private final AppUtil appUtil;
    private final SqlUtil sqlUtil;
    private final JsonUtil jsonUtil;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public Integer countListing(Headers headers, Map<String, Object> filter, List<Map<String, String>> sorting) {
        String sql = listingSqlStatement(filter, sorting, true).toString();
        return sqlUtil.recordCountAble(sql);
    }

    @Override
    public List<Map<String, Object>> getList(Headers headers, Map<String, Object> filter, List<Map<String, String>> sorting) {
        String sql = listingSqlStatement(filter, sorting, false).toString();
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", appUtil.hasColumn(rs, "id"));
            map.put("actor", appUtil.hasColumn(rs, "actor"));
            map.put("action", appUtil.hasColumn(rs, "action"));
            map.put("resourceType", appUtil.hasColumn(rs, "resource_type"));
            map.put("resourceId", appUtil.hasColumn(rs, "resource_id"));
            map.put("sourceIp", appUtil.hasColumn(rs, "source_ip"));
            Object details = appUtil.hasColumn(rs, "details");
            map.put("details", details != null ? jsonUtil.toMap(details.toString()) : Map.of());
            map.put("createdAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "created_at")));
            return map;
        });
    }

    private SQL listingSqlStatement(Map<String, Object> filter, List<Map<String, String>> sorting, boolean isCount) {
        SQL sql = new SQL();
        sql.FROM("audit_logs as al");

        String actor = (String) filter.get("actor");
        String action = (String) filter.get("action");
        String resourceType = (String) filter.get("resourceType");
        String resourceId = (String) filter.get("resourceId");
        String search = (String) filter.get("search");

        if (StringUtils.isNotBlank(actor)) {
            sql.WHERE("lower(al.actor) = lower(" + quote(actor.trim()) + ")");
        }
        if (StringUtils.isNotBlank(action)) {
            sql.WHERE("lower(al.action) = lower(" + quote(action.trim()) + ")");
        }
        if (StringUtils.isNotBlank(resourceType)) {
            sql.WHERE("lower(al.resource_type) = lower(" + quote(resourceType.trim()) + ")");
        }
        if (StringUtils.isNotBlank(resourceId)) {
            sql.WHERE("al.resource_id = " + quote(resourceId.trim()));
        }
        if (StringUtils.isNotBlank(search)) {
            String q = quote("%" + search.replace("*", "").trim() + "%");
            sql.WHERE("(lower(al.actor) LIKE lower(" + q + ") OR lower(al.action) LIKE lower(" + q + ") OR lower(al.resource_type) LIKE lower(" + q + "))");
        }

        if (isCount) {
            sql.SELECT("COUNT(al.id)");
            return sql;
        }
        sql.SELECT("al.id, al.actor, al.action, al.resource_type, al.resource_id, host(al.source_ip) as source_ip, al.details, al.created_at");
        sqlUtil.orderBy(sql, sorting, "al.created_at desc");
        int pageNum = (int) filter.get("pageNum");
        int pageSize = (int) filter.get("pageSize");
        if (pageSize > 0) {
            sql.LIMIT(pageSize);
            sql.OFFSET((pageNum - 1) * pageSize);
        }
        return sql;
    }

    private String quote(String s) {
        return "'" + s.replace("'", "''") + "'";
    }
}
