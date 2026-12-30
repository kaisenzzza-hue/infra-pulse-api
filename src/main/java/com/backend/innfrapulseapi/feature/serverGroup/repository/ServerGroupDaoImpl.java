package com.backend.innfrapulseapi.feature.serverGroup.repository;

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
public class ServerGroupDaoImpl implements ServerGroupDao {

    private final AppUtil appUtil;
    private final SqlUtil sqlUtil;
    private final MsgLocaleUtil msgLocaleUtil;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public Map<String, Object> getSelectionByServerGroupId(Headers headers, UUID id, Boolean isCheckedExist) {
        if (id == null) {
            return null;
        }
        SQL sql = new SQL();
        sql.FROM("server_groups as sg");
        sql.SELECT("sg.id");
        sql.SELECT("sg.group_code");
        sql.SELECT("sg.group_name");
        sql.WHERE("sg.id = " + appUtil.uuidToString(id));
        sql.WHERE("sg.deleted_status = 0");

        List<Map<String, Object>> results = jdbcTemplate.query(sql.toString(), (rs, rowNum) -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", appUtil.hasColumn(rs, "id"));
            map.put("groupCode", appUtil.hasColumn(rs, "group_code"));
            map.put("groupName", appUtil.hasColumn(rs, "group_name"));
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
    public Map<String, Object> getDetailByServerGroupId(Headers headers, UUID id, Boolean isCheckedExist) {
        SQL sql = new SQL();
        sql.FROM("server_groups as sg");
        sql.SELECT("sg.id, sg.group_code, sg.group_name, sg.description, sg.enable_status, sg.created_by, sg.created_at, sg.updated_by, sg.updated_at");
        sql.WHERE("sg.id = " + appUtil.uuidToString(id));
        sql.WHERE("sg.deleted_status = 0");

        List<Map<String, Object>> results = jdbcTemplate.query(sql.toString(), (rs, rowNum) -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", appUtil.hasColumn(rs, "id"));
            map.put("groupCode", appUtil.hasColumn(rs, "group_code"));
            map.put("groupName", appUtil.hasColumn(rs, "group_name"));
            map.put("description", appUtil.hasColumn(rs, "description"));
            map.put("enableStatus", appUtil.hasColumn(rs, "enable_status"));
            map.put("createdBy", appUtil.hasColumn(rs, "created_by"));
            map.put("createdAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "created_at")));
            map.put("updatedBy", appUtil.hasColumn(rs, "updated_by"));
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
            objMap.put("groupCode", appUtil.hasColumn(rs, "group_code"));
            objMap.put("groupName", appUtil.hasColumn(rs, "group_name"));

            if (!listFields.isEmpty()) {
                for (String field : listFields) {
                    switch (field) {
                        case "description" -> objMap.put("description", appUtil.hasColumn(rs, "description"));
                        case "enableStatus" -> objMap.put("enableStatus", appUtil.hasColumn(rs, "enable_status"));
                        case "createdAt" -> objMap.put("createdAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "created_at")));
                        case "updatedAt" -> objMap.put("updatedAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "updated_at")));
                        case "*" -> {
                            objMap.put("description", appUtil.hasColumn(rs, "description"));
                            objMap.put("enableStatus", appUtil.hasColumn(rs, "enable_status"));
                            objMap.put("createdAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "created_at")));
                            objMap.put("updatedAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "updated_at")));
                        }
                        default -> { }
                    }
                }
            }
            return objMap;
        };
    }

    private SQL listingSqlBuilder(Headers headers, Map<String, Object> filter, List<String> fields) {
        SQL sql = new SQL();
        sql.FROM("server_groups as sg");
        sql.WHERE("sg.deleted_status = 0");

        String search = (String) filter.get("search");
        String groupCode = (String) filter.get("groupCode");
        String groupName = (String) filter.get("groupName");
        Integer enableStatus = (Integer) filter.get("enableStatus");
        @SuppressWarnings("unchecked")
        List<UUID> excludeIds = (List<UUID>) filter.get("excludeServerGroupIds");

        if (excludeIds != null && !excludeIds.isEmpty()) {
            StringBuilder inClause = new StringBuilder();
            for (int i = 0; i < excludeIds.size(); i++) {
                if (i > 0) inClause.append(",");
                inClause.append(appUtil.uuidToString(excludeIds.get(i)));
            }
            sql.WHERE("sg.id NOT IN (" + inClause + ")");
        }

        if (StringUtils.isNotBlank(groupCode)) {
            sql.WHERE("lower(sg.group_code) = lower(" + quote(groupCode.trim()) + ")");
        }
        if (StringUtils.isNotBlank(groupName)) {
            sql.WHERE("lower(sg.group_name) LIKE lower(" + quote("%" + groupName.trim() + "%") + ")");
        }
        if (enableStatus != null) {
            sql.WHERE("sg.enable_status = " + enableStatus);
        }
        if (StringUtils.isNotBlank(search)) {
            String q = quote("%" + search.replace("*", "").trim() + "%");
            sql.WHERE("(lower(sg.group_code) LIKE lower(" + q + ") OR lower(sg.group_name) LIKE lower(" + q + "))");
        }

        return sql;
    }

    private SQL listingSqlStatement(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting, boolean isCount) {
        SQL sql = listingSqlBuilder(headers, filter, fields);
        if (isCount) {
            sql.SELECT("COUNT(sg.id)");
            return sql;
        }

        if (fields == null || fields.isEmpty()) {
            sql.SELECT("sg.id, sg.group_code, sg.group_name");
        } else {
            for (String f : fields) {
                sql.SELECT(f);
            }
        }

        sqlUtil.orderBy(sql, sorting, "sg.created_at desc");
        int pageNum = (int) filter.get("pageNum");
        int pageSize = (int) filter.get("pageSize");
        if (pageSize > 0) {
            int offset = (pageNum - 1) * pageSize;
            sql.LIMIT(pageSize);
            sql.OFFSET(offset);
        }
        return sql;
    }

    private String quote(String s) {
        return "'" + s.replace("'", "''") + "'";
    }
}
