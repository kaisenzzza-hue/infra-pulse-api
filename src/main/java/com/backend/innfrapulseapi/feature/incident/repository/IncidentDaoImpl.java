package com.backend.innfrapulseapi.feature.incident.repository;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.util.AppUtil;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
import com.backend.innfrapulseapi.util.SqlUtil;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.apache.ibatis.jdbc.SQL;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Repository
@RequiredArgsConstructor
public class IncidentDaoImpl implements IncidentDao {

    private final AppUtil appUtil;
    private final SqlUtil sqlUtil;
    private final MsgLocaleUtil msgLocaleUtil;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public Integer countListing(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {
        String sql = listingSqlStatement(filter, fields, sorting, true).toString();
        return sqlUtil.recordCountAble(sql);
    }

    @Override
    public List<Map<String, Object>> getList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {
        String sql = listingSqlStatement(filter, fields, sorting, false).toString();
        return jdbcTemplate.query(sql, listMapper(headers));
    }

    @Override
    public Map<String, Object> getDetailByIncidentId(Headers headers, UUID id, Boolean isCheckedExist) {
        SQL sql = new SQL();
        sql.FROM("incidents as i");
        sql.LEFT_OUTER_JOIN("servers as s on s.id = i.server_id");
        sql.LEFT_OUTER_JOIN("alert_rules as ar on ar.id = i.alert_rule_id");
        sql.SELECT("i.id, i.server_id, i.alert_rule_id, i.fingerprint, i.title, i.description, i.severity, i.status, " +
                "i.assigned_to, i.root_cause, i.resolution_note, i.version, i.started_at, i.acknowledged_at, i.acknowledged_by, " +
                "i.resolved_at, i.resolved_by, i.last_notified_at, i.created_at, i.updated_at, " +
                "s.server_code, s.server_name, ar.rule_code, ar.rule_name");
        sql.WHERE("i.id = " + appUtil.uuidToString(id));

        List<Map<String, Object>> results = jdbcTemplate.query(sql.toString(), (rs, rowNum) -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", appUtil.hasColumn(rs, "id"));
            map.put("serverId", appUtil.hasColumn(rs, "server_id"));
            map.put("serverCode", appUtil.hasColumn(rs, "server_code"));
            map.put("serverName", appUtil.hasColumn(rs, "server_name"));
            map.put("alertRuleId", appUtil.hasColumn(rs, "alert_rule_id"));
            map.put("ruleCode", appUtil.hasColumn(rs, "rule_code"));
            map.put("ruleName", appUtil.hasColumn(rs, "rule_name"));
            map.put("fingerprint", appUtil.hasColumn(rs, "fingerprint"));
            map.put("title", appUtil.hasColumn(rs, "title"));
            map.put("description", appUtil.hasColumn(rs, "description"));
            map.put("severity", appUtil.hasColumn(rs, "severity"));
            map.put("status", appUtil.hasColumn(rs, "status"));
            map.put("assignedTo", appUtil.hasColumn(rs, "assigned_to"));
            map.put("rootCause", appUtil.hasColumn(rs, "root_cause"));
            map.put("resolutionNote", appUtil.hasColumn(rs, "resolution_note"));
            map.put("version", appUtil.hasColumn(rs, "version"));
            map.put("startedAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "started_at")));
            map.put("acknowledgedAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "acknowledged_at")));
            map.put("acknowledgedBy", appUtil.hasColumn(rs, "acknowledged_by"));
            map.put("resolvedAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "resolved_at")));
            map.put("resolvedBy", appUtil.hasColumn(rs, "resolved_by"));
            map.put("lastNotifiedAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "last_notified_at")));
            map.put("history", getHistoryByIncidentId(headers, id));
            return map;
        });

        if (results.isEmpty()) {
            if (Boolean.TRUE.equals(isCheckedExist)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, msgLocaleUtil.setMessage(headers.getRequest(), "RECORD_NOT_FOUND"));
            }
            return null;
        }
        return results.get(0);
    }

    private List<Map<String, Object>> getHistoryByIncidentId(Headers headers, UUID incidentId) {
        SQL sql = new SQL();
        sql.FROM("incident_history as ih");
        sql.SELECT("ih.id, ih.action, ih.old_status, ih.new_status, ih.note, ih.actor, ih.created_at");
        sql.WHERE("ih.incident_id = " + appUtil.uuidToString(incidentId));
        sql.ORDER_BY("ih.created_at desc");
        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> {
            Map<String, Object> h = new LinkedHashMap<>();
            h.put("id", appUtil.hasColumn(rs, "id"));
            h.put("action", appUtil.hasColumn(rs, "action"));
            h.put("oldStatus", appUtil.hasColumn(rs, "old_status"));
            h.put("newStatus", appUtil.hasColumn(rs, "new_status"));
            h.put("note", appUtil.hasColumn(rs, "note"));
            h.put("actor", appUtil.hasColumn(rs, "actor"));
            h.put("createdAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "created_at")));
            return h;
        });
    }

    private RowMapper<Map<String, Object>> listMapper(Headers headers) {
        return (rs, rowNum) -> {
            List<String> listFields = headers.getRequestFields() != null ? new ArrayList<>(headers.getRequestFields()) : new ArrayList<>();
            Map<String, Object> objMap = new LinkedHashMap<>();
            objMap.put("id", appUtil.hasColumn(rs, "id"));
            objMap.put("serverId", appUtil.hasColumn(rs, "server_id"));
            objMap.put("title", appUtil.hasColumn(rs, "title"));
            objMap.put("severity", appUtil.hasColumn(rs, "severity"));
            objMap.put("status", appUtil.hasColumn(rs, "status"));
            objMap.put("version", appUtil.hasColumn(rs, "version"));
            objMap.put("startedAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "started_at")));

            if (!listFields.isEmpty()) {
                for (String field : listFields) {
                    switch (field) {
                        case "assignedTo" -> objMap.put("assignedTo", appUtil.hasColumn(rs, "assigned_to"));
                        case "acknowledgedAt" -> objMap.put("acknowledgedAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "acknowledged_at")));
                        case "resolvedAt" -> objMap.put("resolvedAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "resolved_at")));
                        case "*" -> {
                            objMap.put("assignedTo", appUtil.hasColumn(rs, "assigned_to"));
                            objMap.put("acknowledgedAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "acknowledged_at")));
                            objMap.put("resolvedAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "resolved_at")));
                        }
                        default -> { }
                    }
                }
            }
            return objMap;
        };
    }

    private SQL listingSqlBuilder(Map<String, Object> filter) {
        SQL sql = new SQL();
        sql.FROM("incidents as i");

        UUID serverId = (UUID) filter.get("serverId");
        String severity = (String) filter.get("severity");
        String status = (String) filter.get("status");
        String search = (String) filter.get("search");

        if (serverId != null) {
            sql.WHERE("i.server_id = " + appUtil.uuidToString(serverId));
        }
        if (StringUtils.isNotBlank(severity)) {
            sql.WHERE("upper(i.severity) = upper(" + quote(severity.trim()) + ")");
        }
        if (StringUtils.isNotBlank(status)) {
            sql.WHERE("upper(i.status) = upper(" + quote(status.trim()) + ")");
        }
        if (StringUtils.isNotBlank(search)) {
            String q = quote("%" + search.replace("*", "").trim() + "%");
            sql.WHERE("(lower(i.title) LIKE lower(" + q + ") OR lower(i.fingerprint) LIKE lower(" + q + "))");
        }
        return sql;
    }

    private SQL listingSqlStatement(Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting, boolean isCount) {
        SQL sql = listingSqlBuilder(filter);
        if (isCount) {
            sql.SELECT("COUNT(i.id)");
            return sql;
        }
        if (fields == null || fields.isEmpty()) {
            sql.SELECT("i.id, i.server_id, i.title, i.severity, i.status, i.version, i.started_at");
        } else {
            for (String f : fields) {
                sql.SELECT(f);
            }
        }
        sqlUtil.orderBy(sql, sorting, "i.started_at desc");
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
