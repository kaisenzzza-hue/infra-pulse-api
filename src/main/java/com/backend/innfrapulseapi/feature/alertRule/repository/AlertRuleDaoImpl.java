package com.backend.innfrapulseapi.feature.alertRule.repository;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.util.AppUtil;
import com.backend.innfrapulseapi.util.JsonUtil;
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
public class AlertRuleDaoImpl implements AlertRuleDao {

    private final AppUtil appUtil;
    private final SqlUtil sqlUtil;
    private final JsonUtil jsonUtil;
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
    public Map<String, Object> getDetailByAlertRuleId(Headers headers, UUID id, Boolean isCheckedExist) {
        SQL sql = new SQL();
        sql.FROM("alert_rules as ar");
        sql.SELECT("ar.id, ar.rule_code, ar.rule_name, ar.metric_name, ar.operator, ar.threshold, ar.duration_seconds, ar.severity, ar.scope, ar.enabled, ar.description, ar.created_at, ar.updated_at");
        sql.WHERE("ar.id = " + appUtil.uuidToString(id));
        sql.WHERE("ar.deleted_status = 0");

        List<Map<String, Object>> results = jdbcTemplate.query(sql.toString(), (rs, rowNum) -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", appUtil.hasColumn(rs, "id"));
            map.put("ruleCode", appUtil.hasColumn(rs, "rule_code"));
            map.put("ruleName", appUtil.hasColumn(rs, "rule_name"));
            map.put("metricName", appUtil.hasColumn(rs, "metric_name"));
            map.put("operator", appUtil.hasColumn(rs, "operator"));
            map.put("threshold", appUtil.hasColumn(rs, "threshold"));
            map.put("durationSeconds", appUtil.hasColumn(rs, "duration_seconds"));
            map.put("severity", appUtil.hasColumn(rs, "severity"));
            Object scope = appUtil.hasColumn(rs, "scope");
            map.put("scope", scope != null ? jsonUtil.toMap(scope.toString()) : Map.of());
            map.put("enabled", appUtil.hasColumn(rs, "enabled"));
            map.put("description", appUtil.hasColumn(rs, "description"));
            map.put("createdAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "created_at")));
            map.put("updatedAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "updated_at")));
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

    private RowMapper<Map<String, Object>> listMapper(Headers headers) {
        return (rs, rowNum) -> {
            List<String> listFields = headers.getRequestFields() != null ? new ArrayList<>(headers.getRequestFields()) : new ArrayList<>();
            Map<String, Object> objMap = new LinkedHashMap<>();
            objMap.put("id", appUtil.hasColumn(rs, "id"));
            objMap.put("ruleCode", appUtil.hasColumn(rs, "rule_code"));
            objMap.put("ruleName", appUtil.hasColumn(rs, "rule_name"));
            objMap.put("metricName", appUtil.hasColumn(rs, "metric_name"));
            objMap.put("operator", appUtil.hasColumn(rs, "operator"));
            objMap.put("threshold", appUtil.hasColumn(rs, "threshold"));
            objMap.put("severity", appUtil.hasColumn(rs, "severity"));
            objMap.put("enabled", appUtil.hasColumn(rs, "enabled"));

            if (!listFields.isEmpty()) {
                for (String field : listFields) {
                    switch (field) {
                        case "durationSeconds" -> objMap.put("durationSeconds", appUtil.hasColumn(rs, "duration_seconds"));
                        case "description" -> objMap.put("description", appUtil.hasColumn(rs, "description"));
                        case "*" -> {
                            objMap.put("durationSeconds", appUtil.hasColumn(rs, "duration_seconds"));
                            objMap.put("description", appUtil.hasColumn(rs, "description"));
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
        sql.FROM("alert_rules as ar");
        sql.WHERE("ar.deleted_status = 0");

        String severity = (String) filter.get("severity");
        Boolean enabled = (Boolean) filter.get("enabled");
        String search = (String) filter.get("search");

        if (StringUtils.isNotBlank(severity)) {
            sql.WHERE("upper(ar.severity) = upper(" + quote(severity.trim()) + ")");
        }
        if (enabled != null) {
            sql.WHERE("ar.enabled = " + enabled);
        }
        if (StringUtils.isNotBlank(search)) {
            String q = quote("%" + search.replace("*", "").trim() + "%");
            sql.WHERE("(lower(ar.rule_code) LIKE lower(" + q + ") OR lower(ar.rule_name) LIKE lower(" + q + ") OR lower(ar.metric_name) LIKE lower(" + q + "))");
        }
        return sql;
    }

    private SQL listingSqlStatement(Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting, boolean isCount) {
        SQL sql = listingSqlBuilder(filter);
        if (isCount) {
            sql.SELECT("COUNT(ar.id)");
            return sql;
        }
        if (fields == null || fields.isEmpty()) {
            sql.SELECT("ar.id, ar.rule_code, ar.rule_name, ar.metric_name, ar.operator, ar.threshold, ar.severity, ar.enabled");
        } else {
            for (String f : fields) {
                sql.SELECT(f);
            }
        }
        sqlUtil.orderBy(sql, sorting, "ar.created_at desc");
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
