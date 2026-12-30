package com.backend.innfrapulseapi.feature.server.repository;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.feature.serverGroup.repository.ServerGroupDao;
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
public class ServerDaoImpl implements ServerDao {

    private final AppUtil appUtil;
    private final SqlUtil sqlUtil;
    private final JsonUtil jsonUtil;
    private final MsgLocaleUtil msgLocaleUtil;
    private final JdbcTemplate jdbcTemplate;
    private final ServerGroupDao serverGroupDao;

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
    public Map<String, Object> getDetailByServerId(Headers headers, UUID id, Boolean isCheckedExist) {
        SQL sql = new SQL();
        sql.FROM("servers as s");
        sql.LEFT_OUTER_JOIN("server_groups as sg on sg.id = s.group_id");
        sql.LEFT_OUTER_JOIN("monitoring_templates as mt on mt.id = s.template_id");
        sql.SELECT("s.id, s.group_id, s.template_id, s.server_code, s.server_name, s.hostname, host(s.vpn_ip) as vpn_ip, " +
                "s.ssh_port, s.environment, s.operating_system, s.location, s.ssh_username, s.credential_reference, " +
                "s.collection_interval_seconds, s.connect_timeout_ms, s.command_timeout_ms, s.enabled, s.status, " +
                "s.monitoring_enabled_at, s.decommissioned_at, s.owner_team, s.tags, s.inventory, s.check_overrides, " +
                "s.last_seen_at, s.last_collection_at, s.last_success_at, s.created_at, s.updated_at, " +
                "sg.group_code, sg.group_name, mt.code as template_code, mt.revision as template_revision");
        sql.WHERE("s.id = " + appUtil.uuidToString(id));
        sql.WHERE("s.deleted_status = 0");

        List<Map<String, Object>> results = jdbcTemplate.query(sql.toString(), (rs, rowNum) -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", appUtil.hasColumn(rs, "id"));
            map.put("serverCode", appUtil.hasColumn(rs, "server_code"));
            map.put("serverName", appUtil.hasColumn(rs, "server_name"));
            map.put("hostname", appUtil.hasColumn(rs, "hostname"));
            map.put("vpnIp", appUtil.hasColumn(rs, "vpn_ip"));
            map.put("sshPort", appUtil.hasColumn(rs, "ssh_port"));
            map.put("environment", appUtil.hasColumn(rs, "environment"));
            map.put("operatingSystem", appUtil.hasColumn(rs, "operating_system"));
            map.put("location", appUtil.hasColumn(rs, "location"));
            map.put("sshUsername", appUtil.hasColumn(rs, "ssh_username"));
            map.put("credentialReference", appUtil.hasColumn(rs, "credential_reference"));
            map.put("collectionIntervalSeconds", appUtil.hasColumn(rs, "collection_interval_seconds"));
            map.put("connectTimeoutMs", appUtil.hasColumn(rs, "connect_timeout_ms"));
            map.put("commandTimeoutMs", appUtil.hasColumn(rs, "command_timeout_ms"));
            map.put("enabled", appUtil.hasColumn(rs, "enabled"));
            map.put("status", appUtil.hasColumn(rs, "status"));
            map.put("ownerTeam", appUtil.hasColumn(rs, "owner_team"));
            map.put("tags", parseJsonMap(appUtil.hasColumn(rs, "tags")));
            map.put("inventory", parseJsonMap(appUtil.hasColumn(rs, "inventory")));
            map.put("checkOverrides", parseJsonMap(appUtil.hasColumn(rs, "check_overrides")));
            map.put("monitoringEnabledAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "monitoring_enabled_at")));
            map.put("lastSeenAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "last_seen_at")));
            map.put("lastCollectionAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "last_collection_at")));
            map.put("lastSuccessAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "last_success_at")));
            map.put("createdAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "created_at")));
            map.put("updatedAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "updated_at")));

            UUID groupId = (UUID) appUtil.hasColumn(rs, "group_id");
            map.put("serverGroup", groupId != null ? serverGroupDao.getSelectionByServerGroupId(headers, groupId, false) : null);

            UUID templateId = (UUID) appUtil.hasColumn(rs, "template_id");
            if (templateId != null) {
                Map<String, Object> tmpl = new LinkedHashMap<>();
                tmpl.put("id", templateId);
                tmpl.put("code", appUtil.hasColumn(rs, "template_code"));
                tmpl.put("revision", appUtil.hasColumn(rs, "template_revision"));
                map.put("template", tmpl);
            } else {
                map.put("template", null);
            }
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

    @Override
    public List<Map<String, Object>> getCollectionHistory(Headers headers, UUID serverId, int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 200);
        SQL sql = new SQL();
        sql.FROM("collection_history as ch");
        sql.SELECT("ch.id, ch.server_id, ch.collection_started_at, ch.collected_at, ch.success, ch.partial_success, ch.duration_ms, ch.error_code, ch.error_message, ch.failed_metric_families");
        sql.WHERE("ch.server_id = " + appUtil.uuidToString(serverId));
        sql.ORDER_BY("ch.collected_at desc");
        sql.LIMIT(safeLimit);

        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", appUtil.hasColumn(rs, "id"));
            map.put("serverId", appUtil.hasColumn(rs, "server_id"));
            map.put("collectionStartedAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "collection_started_at")));
            map.put("collectedAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "collected_at")));
            map.put("success", appUtil.hasColumn(rs, "success"));
            map.put("partialSuccess", appUtil.hasColumn(rs, "partial_success"));
            map.put("durationMs", appUtil.hasColumn(rs, "duration_ms"));
            map.put("errorCode", appUtil.hasColumn(rs, "error_code"));
            map.put("errorMessage", appUtil.hasColumn(rs, "error_message"));
            map.put("failedMetricFamilies", parseJsonMap(appUtil.hasColumn(rs, "failed_metric_families")));
            return map;
        });
    }

    private Map<String, Object> parseJsonMap(Object raw) {
        if (raw == null) return Map.of();
        try {
            return jsonUtil.toMap(raw.toString());
        } catch (Exception e) {
            return Map.of();
        }
    }

    private RowMapper<Map<String, Object>> listMapper(Headers headers) {
        return (rs, rowNum) -> {
            List<String> listFields = headers.getRequestFields() != null ? new ArrayList<>(headers.getRequestFields()) : new ArrayList<>();
            Map<String, Object> objMap = new LinkedHashMap<>();
            objMap.put("id", appUtil.hasColumn(rs, "id"));
            objMap.put("serverCode", appUtil.hasColumn(rs, "server_code"));
            objMap.put("serverName", appUtil.hasColumn(rs, "server_name"));
            objMap.put("vpnIp", appUtil.hasColumn(rs, "vpn_ip"));
            objMap.put("environment", appUtil.hasColumn(rs, "environment"));
            objMap.put("status", appUtil.hasColumn(rs, "status"));
            objMap.put("enabled", appUtil.hasColumn(rs, "enabled"));

            if (!listFields.isEmpty()) {
                for (String field : listFields) {
                    switch (field) {
                        case "hostname" -> objMap.put("hostname", appUtil.hasColumn(rs, "hostname"));
                        case "operatingSystem" -> objMap.put("operatingSystem", appUtil.hasColumn(rs, "operating_system"));
                        case "location" -> objMap.put("location", appUtil.hasColumn(rs, "location"));
                        case "ownerTeam" -> objMap.put("ownerTeam", appUtil.hasColumn(rs, "owner_team"));
                        case "lastSuccessAt" -> objMap.put("lastSuccessAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "last_success_at")));
                        case "serverGroup" -> objMap.put("serverGroup", serverGroupDao.getSelectionByServerGroupId(headers, (UUID) appUtil.hasColumn(rs, "group_id"), false));
                        case "*" -> {
                            objMap.put("hostname", appUtil.hasColumn(rs, "hostname"));
                            objMap.put("operatingSystem", appUtil.hasColumn(rs, "operating_system"));
                            objMap.put("location", appUtil.hasColumn(rs, "location"));
                            objMap.put("ownerTeam", appUtil.hasColumn(rs, "owner_team"));
                            objMap.put("lastSuccessAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "last_success_at")));
                            objMap.put("serverGroup", serverGroupDao.getSelectionByServerGroupId(headers, (UUID) appUtil.hasColumn(rs, "group_id"), false));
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
        sql.FROM("servers as s");
        sql.WHERE("s.deleted_status = 0");

        String search = (String) filter.get("search");
        UUID groupId = (UUID) filter.get("groupId");
        String environment = (String) filter.get("environment");
        String status = (String) filter.get("status");
        Boolean enabled = (Boolean) filter.get("enabled");

        if (groupId != null) {
            sql.WHERE("s.group_id = " + appUtil.uuidToString(groupId));
        }
        if (StringUtils.isNotBlank(environment)) {
            sql.WHERE("lower(s.environment) = lower(" + quote(environment.trim()) + ")");
        }
        if (StringUtils.isNotBlank(status)) {
            sql.WHERE("upper(s.status) = upper(" + quote(status.trim()) + ")");
        }
        if (enabled != null) {
            sql.WHERE("s.enabled = " + enabled);
        }
        if (StringUtils.isNotBlank(search)) {
            String q = quote("%" + search.replace("*", "").trim() + "%");
            sql.WHERE("(lower(s.server_code) LIKE lower(" + q + ") OR lower(s.server_name) LIKE lower(" + q + ") OR host(s.vpn_ip) LIKE " + q + ")");
        }
        return sql;
    }

    private SQL listingSqlStatement(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting, boolean isCount) {
        SQL sql = listingSqlBuilder(filter);
        if (isCount) {
            sql.SELECT("COUNT(s.id)");
            return sql;
        }
        if (fields == null || fields.isEmpty()) {
            sql.SELECT("s.id, s.server_code, s.server_name, host(s.vpn_ip) as vpn_ip, s.environment, s.status, s.enabled");
        } else {
            for (String f : fields) {
                sql.SELECT(f);
            }
        }
        sqlUtil.orderBy(sql, sorting, "s.created_at desc");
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
