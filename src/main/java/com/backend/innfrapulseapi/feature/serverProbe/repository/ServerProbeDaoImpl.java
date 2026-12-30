package com.backend.innfrapulseapi.feature.serverProbe.repository;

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
public class ServerProbeDaoImpl implements ServerProbeDao {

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
    public Map<String, Object> getDetailByProbeId(Headers headers, UUID id, Boolean isCheckedExist) {
        SQL sql = new SQL();
        sql.FROM("server_probes as sp");
        sql.SELECT("sp.id, sp.server_id, sp.probe_code, sp.probe_type, sp.target, sp.interval_seconds, sp.timeout_ms, sp.enabled, sp.expectations, sp.created_at, sp.updated_at");
        sql.WHERE("sp.id = " + appUtil.uuidToString(id));
        sql.WHERE("sp.deleted_status = 0");

        List<Map<String, Object>> results = jdbcTemplate.query(sql.toString(), (rs, rowNum) -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", appUtil.hasColumn(rs, "id"));
            map.put("serverId", appUtil.hasColumn(rs, "server_id"));
            map.put("probeCode", appUtil.hasColumn(rs, "probe_code"));
            map.put("probeType", appUtil.hasColumn(rs, "probe_type"));
            map.put("target", appUtil.hasColumn(rs, "target"));
            map.put("intervalSeconds", appUtil.hasColumn(rs, "interval_seconds"));
            map.put("timeoutMs", appUtil.hasColumn(rs, "timeout_ms"));
            map.put("enabled", appUtil.hasColumn(rs, "enabled"));
            Object exp = appUtil.hasColumn(rs, "expectations");
            map.put("expectations", exp != null ? jsonUtil.toMap(exp.toString()) : Map.of());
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
            objMap.put("serverId", appUtil.hasColumn(rs, "server_id"));
            objMap.put("probeCode", appUtil.hasColumn(rs, "probe_code"));
            objMap.put("probeType", appUtil.hasColumn(rs, "probe_type"));
            objMap.put("target", appUtil.hasColumn(rs, "target"));
            objMap.put("enabled", appUtil.hasColumn(rs, "enabled"));

            if (!listFields.isEmpty()) {
                for (String field : listFields) {
                    switch (field) {
                        case "intervalSeconds" -> objMap.put("intervalSeconds", appUtil.hasColumn(rs, "interval_seconds"));
                        case "timeoutMs" -> objMap.put("timeoutMs", appUtil.hasColumn(rs, "timeout_ms"));
                        case "expectations" -> {
                            Object exp = appUtil.hasColumn(rs, "expectations");
                            objMap.put("expectations", exp != null ? jsonUtil.toMap(exp.toString()) : Map.of());
                        }
                        case "*" -> {
                            objMap.put("intervalSeconds", appUtil.hasColumn(rs, "interval_seconds"));
                            objMap.put("timeoutMs", appUtil.hasColumn(rs, "timeout_ms"));
                            Object exp = appUtil.hasColumn(rs, "expectations");
                            objMap.put("expectations", exp != null ? jsonUtil.toMap(exp.toString()) : Map.of());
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
        sql.FROM("server_probes as sp");
        sql.WHERE("sp.deleted_status = 0");

        UUID serverId = (UUID) filter.get("serverId");
        String probeType = (String) filter.get("probeType");
        Boolean enabled = (Boolean) filter.get("enabled");
        String search = (String) filter.get("search");

        if (serverId != null) {
            sql.WHERE("sp.server_id = " + appUtil.uuidToString(serverId));
        }
        if (StringUtils.isNotBlank(probeType)) {
            sql.WHERE("upper(sp.probe_type) = upper(" + quote(probeType.trim()) + ")");
        }
        if (enabled != null) {
            sql.WHERE("sp.enabled = " + enabled);
        }
        if (StringUtils.isNotBlank(search)) {
            String q = quote("%" + search.replace("*", "").trim() + "%");
            sql.WHERE("(lower(sp.probe_code) LIKE lower(" + q + ") OR lower(sp.target) LIKE lower(" + q + "))");
        }
        return sql;
    }

    private SQL listingSqlStatement(Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting, boolean isCount) {
        SQL sql = listingSqlBuilder(filter);
        if (isCount) {
            sql.SELECT("COUNT(sp.id)");
            return sql;
        }
        if (fields == null || fields.isEmpty()) {
            sql.SELECT("sp.id, sp.server_id, sp.probe_code, sp.probe_type, sp.target, sp.enabled");
        } else {
            for (String f : fields) {
                sql.SELECT(f);
            }
        }
        sqlUtil.orderBy(sql, sorting, "sp.created_at desc");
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
