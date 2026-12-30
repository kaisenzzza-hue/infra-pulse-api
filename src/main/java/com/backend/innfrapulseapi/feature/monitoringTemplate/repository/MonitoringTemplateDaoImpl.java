package com.backend.innfrapulseapi.feature.monitoringTemplate.repository;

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
public class MonitoringTemplateDaoImpl implements MonitoringTemplateDao {

    private final AppUtil appUtil;
    private final SqlUtil sqlUtil;
    private final JsonUtil jsonUtil;
    private final MsgLocaleUtil msgLocaleUtil;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public Integer countListing(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {
        String sql = listingSqlStatement(headers, filter, fields, sorting, true).toString();
        return sqlUtil.recordCountAble(sql);
    }

    @Override
    public List<Map<String, Object>> getList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {
        String sql = listingSqlStatement(headers, filter, fields, sorting, false).toString();
        return jdbcTemplate.query(sql, listMapper(headers));
    }

    @Override
    public Map<String, Object> getDetailByTemplateId(Headers headers, UUID id, Boolean isCheckedExist) {
        SQL sql = new SQL();
        sql.FROM("monitoring_templates as mt");
        sql.SELECT("mt.id, mt.code, mt.revision, mt.parent_id, mt.checks, mt.created_by, mt.created_at, mt.updated_at");
        sql.WHERE("mt.id = " + appUtil.uuidToString(id));
        sql.WHERE("mt.deleted_status = 0");

        List<Map<String, Object>> results = jdbcTemplate.query(sql.toString(), (rs, rowNum) -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", appUtil.hasColumn(rs, "id"));
            map.put("code", appUtil.hasColumn(rs, "code"));
            map.put("revision", appUtil.hasColumn(rs, "revision"));
            map.put("parentId", appUtil.hasColumn(rs, "parent_id"));
            Object checks = appUtil.hasColumn(rs, "checks");
            map.put("checks", checks != null ? jsonUtil.toMap(checks.toString()) : Map.of());
            map.put("createdBy", appUtil.hasColumn(rs, "created_by"));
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
            objMap.put("code", appUtil.hasColumn(rs, "code"));
            objMap.put("revision", appUtil.hasColumn(rs, "revision"));

            if (!listFields.isEmpty()) {
                for (String field : listFields) {
                    switch (field) {
                        case "parentId" -> objMap.put("parentId", appUtil.hasColumn(rs, "parent_id"));
                        case "checks" -> {
                            Object checks = appUtil.hasColumn(rs, "checks");
                            objMap.put("checks", checks != null ? jsonUtil.toMap(checks.toString()) : Map.of());
                        }
                        case "createdAt" -> objMap.put("createdAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "created_at")));
                        case "*" -> {
                            objMap.put("parentId", appUtil.hasColumn(rs, "parent_id"));
                            Object checks = appUtil.hasColumn(rs, "checks");
                            objMap.put("checks", checks != null ? jsonUtil.toMap(checks.toString()) : Map.of());
                            objMap.put("createdAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "created_at")));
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
        sql.FROM("monitoring_templates as mt");
        sql.WHERE("mt.deleted_status = 0");

        String search = (String) filter.get("search");
        String code = (String) filter.get("code");

        if (StringUtils.isNotBlank(code)) {
            sql.WHERE("lower(mt.code) = lower(" + quote(code.trim()) + ")");
        }
        if (StringUtils.isNotBlank(search)) {
            String q = quote("%" + search.replace("*", "").trim() + "%");
            sql.WHERE("lower(mt.code) LIKE lower(" + q + ")");
        }
        return sql;
    }

    private SQL listingSqlStatement(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting, boolean isCount) {
        SQL sql = listingSqlBuilder(filter);
        if (isCount) {
            sql.SELECT("COUNT(mt.id)");
            return sql;
        }
        if (fields == null || fields.isEmpty()) {
            sql.SELECT("mt.id, mt.code, mt.revision");
        } else {
            for (String f : fields) {
                sql.SELECT(f);
            }
        }
        sqlUtil.orderBy(sql, sorting, "mt.code asc, mt.revision desc");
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
