package com.backend.innfrapulseapi.feature.sshCredential.repository;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.util.AppUtil;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class SshCredentialDaoImpl implements SshCredentialDao {

    private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;
    private final AppUtil appUtil;

    @Override
    public Integer countListing(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        String where = buildWhere(filter, params);
        String sql = "SELECT COUNT(*) FROM ssh_credentials c WHERE " + where;
        Integer count = namedParameterJdbcTemplate.queryForObject(sql, params, Integer.class);
        return count != null ? count : 0;
    }

    @Override
    public List<Map<String, Object>> getListing(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        String where = buildWhere(filter, params);

        int pageNum = (int) filter.getOrDefault("pageNum", 1);
        int pageSize = (int) filter.getOrDefault("pageSize", 20);

        StringBuilder sql = new StringBuilder();
        sql.append("SELECT c.id, c.credential_code, c.credential_name, c.auth_type, c.private_key_path, ")
           .append("(c.private_key_content_encrypted IS NOT NULL AND c.private_key_content_encrypted <> '') AS has_private_key, ")
           .append("(c.password_encrypted IS NOT NULL AND c.password_encrypted <> '') AS has_password, ")
           .append("c.description, c.enabled, c.created_at, c.updated_at ")
           .append("FROM ssh_credentials c WHERE ").append(where)
           .append(" ORDER BY c.credential_name ASC");

        if (pageSize > 0) {
            sql.append(" LIMIT :limit OFFSET :offset");
            params.addValue("limit", pageSize);
            params.addValue("offset", (Math.max(1, pageNum) - 1) * pageSize);
        }

        return namedParameterJdbcTemplate.query(sql.toString(), params, (rs, rowNum) -> {
            Map<String, Object> objMap = new LinkedHashMap<>();
            objMap.put("id", appUtil.hasColumn(rs, "id"));
            objMap.put("credentialCode", appUtil.hasColumn(rs, "credential_code"));
            objMap.put("credentialName", appUtil.hasColumn(rs, "credential_name"));
            objMap.put("authType", appUtil.hasColumn(rs, "auth_type"));
            objMap.put("privateKeyPath", appUtil.hasColumn(rs, "private_key_path"));
            objMap.put("hasPrivateKey", appUtil.hasColumn(rs, "has_private_key"));
            objMap.put("hasPassword", appUtil.hasColumn(rs, "has_password"));
            objMap.put("description", appUtil.hasColumn(rs, "description"));
            objMap.put("enabled", appUtil.hasColumn(rs, "enabled"));
            objMap.put("createdAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "created_at")));
            objMap.put("updatedAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "updated_at")));
            return objMap;
        });
    }

    @Override
    public Map<String, Object> getDetailById(Headers headers, UUID id) {
        String sql = "SELECT c.id, c.credential_code, c.credential_name, c.auth_type, c.private_key_path, " +
                "(c.private_key_content_encrypted IS NOT NULL AND c.private_key_content_encrypted <> '') AS has_private_key, " +
                "(c.passphrase_encrypted IS NOT NULL AND c.passphrase_encrypted <> '') AS has_passphrase, " +
                "(c.password_encrypted IS NOT NULL AND c.password_encrypted <> '') AS has_password, " +
                "c.description, c.enabled, c.created_at, c.updated_at " +
                "FROM ssh_credentials c WHERE c.id = :id AND c.deleted_status = 0";

        MapSqlParameterSource params = new MapSqlParameterSource().addValue("id", id);
        List<Map<String, Object>> rows = namedParameterJdbcTemplate.query(sql, params, (rs, rowNum) -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", appUtil.hasColumn(rs, "id"));
            map.put("credentialCode", appUtil.hasColumn(rs, "credential_code"));
            map.put("credentialName", appUtil.hasColumn(rs, "credential_name"));
            map.put("authType", appUtil.hasColumn(rs, "auth_type"));
            map.put("privateKeyPath", appUtil.hasColumn(rs, "private_key_path"));
            map.put("hasPrivateKey", appUtil.hasColumn(rs, "has_private_key"));
            map.put("hasPassphrase", appUtil.hasColumn(rs, "has_passphrase"));
            map.put("hasPassword", appUtil.hasColumn(rs, "has_password"));
            map.put("description", appUtil.hasColumn(rs, "description"));
            map.put("enabled", appUtil.hasColumn(rs, "enabled"));
            map.put("createdAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "created_at")));
            map.put("updatedAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "updated_at")));
            return map;
        });

        return rows.isEmpty() ? null : rows.get(0);
    }

    private String buildWhere(Map<String, Object> filter, MapSqlParameterSource params) {
        StringBuilder where = new StringBuilder("c.deleted_status = 0");
        String search = (String) filter.get("search");
        String authType = (String) filter.get("authType");
        Boolean enabled = (Boolean) filter.get("enabled");

        if (StringUtils.isNotBlank(search)) {
            where.append(" AND (LOWER(c.credential_code) LIKE :search OR LOWER(c.credential_name) LIKE :search)");
            params.addValue("search", "%" + search.trim().toLowerCase() + "%");
        }
        if (StringUtils.isNotBlank(authType)) {
            where.append(" AND c.auth_type = :authType");
            params.addValue("authType", authType.trim().toUpperCase());
        }
        if (enabled != null) {
            where.append(" AND c.enabled = :enabled");
            params.addValue("enabled", enabled);
        }
        return where.toString();
    }
}
