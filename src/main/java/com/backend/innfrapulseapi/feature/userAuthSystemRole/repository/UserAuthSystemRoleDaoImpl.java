package com.backend.innfrapulseapi.feature.userAuthSystemRole.repository;

import com.backend.innfrapulseapi.feature.userAuth.repository.UserAuthDao;
import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.util.AppUtil;
import lombok.RequiredArgsConstructor;
import org.apache.ibatis.jdbc.SQL;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class UserAuthSystemRoleDaoImpl implements UserAuthSystemRoleDao {

    private final AppUtil appUtil;
    private final JdbcTemplate jdbcTemplate;
    private final UserAuthDao userAuthDao;

    /**
     * Inlined from the monolith's SystemRoleDao.getSelectionListBySystemRoleId.
     * The systemRole feature package is owned by another worker, so the identical lookup
     * is executed here against the same Postgres tables instead of depending on that DAO.
     */
    private Map<String, Object> getSelectionListBySystemRoleId(Headers headers, UUID systemRoleId, Boolean isCheckedExist) {

        String sql = new SQL() {{

            FROM("company_system_role as csr");

            LEFT_OUTER_JOIN("company_system_role_title as csrt on csrt.company_system_role_id = csr.company_system_role_id and csrt.lang = '"+ headers.getLanguage() +"' and csrt.enable_status = 1 and csrt.deleted_status = 0");

            WHERE("csr.company_system_role_id" + appUtil.uuidToStringWithQuote(systemRoleId));

            AND();
            WHERE("csr.enable_status = 1", "csr.deleted_status = 0");

            SELECT("csr.company_system_role_id");
            SELECT("csr.company_system_role_code");
            SELECT("COALESCE(csrt.role_title, csr.role_title) as role_title_lang");

        }}.toString();

        RowMapper<Map<String, Object>> mapper = (rs, rowNum) -> {

            Map<String, Object> objMap = new LinkedHashMap<>();
            objMap.put("systemRoleId", appUtil.hasColumn(rs, "company_system_role_id"));
            objMap.put("systemRoleCode", appUtil.hasColumn(rs, "company_system_role_code"));
            objMap.put("roleTitle", appUtil.hasColumn(rs, "role_title_lang"));

            return objMap;
        };

        try {

            return jdbcTemplate.queryForObject(sql, mapper);

        } catch (Exception e) {

            if (Boolean.TRUE.equals(isCheckedExist)) {

                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Company System Role ID is not found!");
            }

            return null;
        }
    }

    @Override
    public List<Map<String, Object>> getListByUserAuthId(Headers headers, UUID userAuthId, Boolean isCheckedExist) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        params.addValue("userAuthId", userAuthId);

        String sql = new SQL(){{
            SELECT("uasr.user_auth_id");
            SELECT("uasr.company_system_role_id");
            FROM("user_auth_system_role as uasr");
            JOIN("company_system_role as csr on csr.company_system_role_id = uasr.company_system_role_id");
            WHERE("uasr.user_auth_id" + appUtil.uuidToStringWithQuote(userAuthId));
            AND();
            WHERE("uasr.visible_status = 1",
                    "uasr.enable_status = 1",
                    "uasr.deleted_status = 0",
                    "csr.visible_status = 1",
                    "csr.enable_status = 1",
                    "csr.deleted_status = 0"
            );
        }}.toString();

        RowMapper<Map<String, Object>> mapper = (rs, rowNum) -> {

            Map<String, Object> objMap = new LinkedHashMap<>();
            objMap.put("systemRole", getSelectionListBySystemRoleId(headers, (UUID) appUtil.hasColumn(rs, "company_system_role_id"), false));

            return objMap;
        };

        try {
            return jdbcTemplate.query(sql, mapper);
        }
        catch (Exception e){
            if(Boolean.TRUE.equals(isCheckedExist)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User Auth ID is not found!");
            }
            return null;
        }
    }
}
