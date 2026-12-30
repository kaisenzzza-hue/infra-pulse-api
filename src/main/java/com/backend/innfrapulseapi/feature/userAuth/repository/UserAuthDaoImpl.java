package com.backend.innfrapulseapi.feature.userAuth.repository;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.feature.appSystemAuthority.util.AppSystemAuthorityUtil;
import com.backend.innfrapulseapi.feature.userAuth.util.UserAuthUtil;
import com.backend.innfrapulseapi.feature.userAuthSystemRole.util.UserAuthSystemRoleUtil;
import com.backend.innfrapulseapi.feature.userAuthSystemRoleAuthorityExtend.util.UserAuthSystemRoleAuthorityExtendUtil;
import com.backend.innfrapulseapi.util.AppUtil;
import com.backend.innfrapulseapi.util.AuthorityUtil;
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

import java.time.LocalDateTime;
import java.util.*;

/**
 * Ported from monolith app/userAuth/repository/UserAuthDaoImpl.java.
 *
 * Adaptations:
 *  - org.json.JSONObject -> the identity-service JsonUtil (Jackson based)
 *  - org.apache.logging.log4j.util.Strings -> org.apache.commons.lang3.StringUtils
 *  - the light reference entities (company / subCompany / branch / userPosition /
 *    userDepartment / fileManager) have no util class in the identity-service, the
 *    selection helpers are provided by UserAuthUtil
 *  - the branch / company_user_position / company_user_department title columns are read from the
 *    base table because the identity-service schema does not create a translation table for them
 */
@Repository
@RequiredArgsConstructor
public class UserAuthDaoImpl implements UserAuthDao {

    private final JdbcTemplate jdbcTemplate;
    private final AuthorityUtil authorityUtil;
    private final UserAuthUtil userAuthUtil;
    private final UserAuthSystemRoleUtil userAuthSystemRoleUtil;
    private final UserAuthSystemRoleAuthorityExtendUtil userAuthSystemRoleAuthorityExtendUtil;
    private final AppSystemAuthorityUtil appSystemAuthorityUtil;
    private final SqlUtil sqlUtil;
    private final JsonUtil jsonUtil;
    private final AppUtil appUtil;
    private final MsgLocaleUtil msgLocaleUtil;

    /**
     * Replacement for the monolith AppUtil.localDateTimePassValue which is not part of the
     * identity-service AppUtil. The values read through AppUtil.hasColumn() for TIMESTAMP
     * columns are returned as a "yyyy-MM-dd HH:mm:ss" string.
     */
    private LocalDateTime localDateTimePassValue(Object dateTime) {

        if (dateTime == null) {
            return null;
        }

        if (dateTime instanceof LocalDateTime localDateTime) {
            return localDateTime;
        }

        String value = dateTime.toString();

        if (value.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}")) {
            value += ":00";
        }

        try {

            return LocalDateTime.parse(value, java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        } catch (Exception e) {

            return null;
        }
    }

    private RowMapper<Map<String, Object>> listMapper(Headers headers, List<String> fields) {

        return (rs, rowNum) -> {

            List<String> listFields = headers.getRequestFields() != null ? (List<String>) headers.getRequestFields() : new ArrayList<>();

            Map<String, Object> objMap = new LinkedHashMap<>();
            objMap.put("userAuthId", appUtil.hasColumn(rs, "user_auth_id"));
            objMap.put("accountNumber", appUtil.hasColumn(rs, "account_number"));
            objMap.put("username", appUtil.hasColumn(rs, "username"));

            Map<String, Object> createdByMap = null;
            Map<String, Object> updatedByMap = null;

            if (!listFields.isEmpty()) {

                for (String field : listFields) {

                    switch (field) {

                        case "staffId":
                            objMap.put("staffId", appUtil.hasColumn(rs, "staff_id"));
                            break;

                        case "firstName":
                            objMap.put("firstName", appUtil.hasColumn(rs, "first_name"));
                            break;

                        case "lastName":
                            objMap.put("lastName", appUtil.hasColumn(rs, "last_name"));
                            break;

                        case "fullName":
                            objMap.put("fullName", appUtil.hasColumn(rs, "full_name"));
                            break;

                        case "gender":
                            objMap.put("gender", appUtil.hasColumn(rs, "gender"));
                            break;

                        case "contactPhone":
                            objMap.put("contactPhone", appUtil.hasColumn(rs, "contact_phone"));
                            break;

                        case "tlChatSecretId":
                            objMap.put("tlChatSecretId", appUtil.hasColumn(rs, "tl_chat_secret_id"));
                            break;

                        case "userPosition":
                            Map<String, Object> userPositionMap = new LinkedHashMap<>();
                            userPositionMap.put("userPositionId", appUtil.hasColumn(rs, "company_user_position_id"));
                            userPositionMap.put("userPositionCode", appUtil.hasColumn(rs, "company_user_position_code"));
                            userPositionMap.put("userPositionTitle", appUtil.hasColumn(rs, "user_position_title_lang"));

                            objMap.put("userPosition", (userPositionMap.get("userPositionId") != null && userPositionMap.get("userPositionCode") != null && userPositionMap.get("userPositionTitle") != null) ? userPositionMap : userAuthUtil.getSelectionByUserPositionId(headers, (UUID) appUtil.hasColumn(rs, "company_user_position_id"), false));
                            break;

                        case "userDepartment":
                            Map<String, Object> userDepartmentMap = new LinkedHashMap<>();
                            userDepartmentMap.put("userDepartmentId", appUtil.hasColumn(rs, "company_user_department_id"));
                            userDepartmentMap.put("userDepartmentCode", appUtil.hasColumn(rs, "company_user_department_code"));
                            userDepartmentMap.put("userDepartmentTitle", appUtil.hasColumn(rs, "user_department_title_lang"));

                            objMap.put("userDepartment", (userDepartmentMap.get("userDepartmentId") != null && userDepartmentMap.get("userDepartmentCode") != null && userDepartmentMap.get("userDepartmentTitle") != null) ? userDepartmentMap : userAuthUtil.getSelectionByUserDepartmentId(headers, (UUID) appUtil.hasColumn(rs, "company_user_department_id"), false));
                            break;

                        case "operationActiveStatus":
                            objMap.put("operationActiveStatus", appUtil.hasColumn(rs, "operation_active_status"));
                            break;

                        case "activeStatus":
                            objMap.put("activeStatus", appUtil.hasColumn(rs, "active_status"));
                            break;

                        case "enableStatus":
                            objMap.put("enableStatus", appUtil.hasColumn(rs, "enable_status"));
                            break;

                        case "createdInfo":
                            createdByMap = new LinkedHashMap<>();
                            createdByMap.put("userAuthId", appUtil.hasColumn(rs, "uau_created_by"));
                            createdByMap.put("username", appUtil.hasColumn(rs, "uau_created_by_username"));
                            createdByMap.put("fullName", appUtil.hasColumn(rs, "uau_created_by_full_name"));

                            objMap.put("createdBy", (createdByMap.get("userAuthId") != null && createdByMap.get("username") != null && createdByMap.get("fullName") != null) ? createdByMap : userAuthUtil.getSelectionByUserAuthId(headers, (UUID) createdByMap.get("userAuthId"), false));
                            objMap.put("createdAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "uau_created_at")));
                            break;

                        case "updatedInfo":
                            updatedByMap = new LinkedHashMap<>();
                            updatedByMap.put("userAuthId", appUtil.hasColumn(rs, "uau_updated_by"));
                            updatedByMap.put("username", appUtil.hasColumn(rs, "uau_updated_by_username"));
                            updatedByMap.put("fullName", appUtil.hasColumn(rs, "uau_updated_by_full_name"));

                            objMap.put("updatedBy", (updatedByMap.get("userAuthId") != null && updatedByMap.get("username") != null && updatedByMap.get("fullName") != null) ? updatedByMap : userAuthUtil.getSelectionByUserAuthId(headers, (UUID) updatedByMap.get("userAuthId"), false));
                            objMap.put("updatedAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "uau_updated_at")));
                            break;

                        case "createdBy":
                            createdByMap = new LinkedHashMap<>();
                            createdByMap.put("userAuthId", appUtil.hasColumn(rs, "uau_created_by"));
                            createdByMap.put("username", appUtil.hasColumn(rs, "uau_created_by_username"));
                            createdByMap.put("fullName", appUtil.hasColumn(rs, "uau_created_by_full_name"));

                            objMap.put("createdBy", (createdByMap.get("userAuthId") != null && createdByMap.get("username") != null && createdByMap.get("fullName") != null) ? createdByMap : userAuthUtil.getSelectionByUserAuthId(headers, (UUID) createdByMap.get("userAuthId"), false));
                            break;

                        case "createdAt":
                            objMap.put("createdAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "uau_created_at")));
                            break;

                        case "updatedBy":
                            updatedByMap = new LinkedHashMap<>();
                            updatedByMap.put("userAuthId", appUtil.hasColumn(rs, "uau_updated_by"));
                            updatedByMap.put("username", appUtil.hasColumn(rs, "uau_updated_by_username"));
                            updatedByMap.put("fullName", appUtil.hasColumn(rs, "uau_updated_by_full_name"));

                            objMap.put("updatedBy", (updatedByMap.get("userAuthId") != null && updatedByMap.get("username") != null && updatedByMap.get("fullName") != null) ? updatedByMap : userAuthUtil.getSelectionByUserAuthId(headers, (UUID) updatedByMap.get("userAuthId"), false));
                            break;
                        case "updatedAt":
                            objMap.put("updatedAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "uau_updated_at")));
                            break;

                    }
                }
            }

            return objMap;
        };
    }

    private SQL listingSqlBuilder(Headers headers, Map<String, Object> filter, List<String> fields) {

        List<String> aliasTables = new ArrayList<>(sqlUtil.aliasTableGenerate(fields));

        String search = (String) filter.get("search");

        List<UUID> userPositionIds = (List<UUID>) filter.get("userPositionIds");
        List<UUID> userDepartmentIds = (List<UUID>) filter.get("userDepartmentIds");

        List<String> accountNumbers = (List<String>) filter.get("accountNumbers");
        List<String> usernames = (List<String>) filter.get("usernames");

        Integer operationActiveStatus = (Integer) filter.get("operationActiveStatus");
        Integer activeStatus = (Integer) filter.get("activeStatus");
        Integer enableStatus = (Integer) filter.get("enableStatus");

        SQL sql = new SQL() {};

        sql.FROM("user_auth as uau");

        if (aliasTables.contains("cud")) {

            sql.LEFT_OUTER_JOIN("company_user_department as cud on cud.company_user_department_id = uau.company_user_department_id");
        }

        if (aliasTables.contains("cup")) {

            sql.LEFT_OUTER_JOIN("company_user_position as cup on cup.company_user_position_id = uau.company_user_position_id");
        }

        if (aliasTables.contains("uaucrb")) {

            sql.LEFT_OUTER_JOIN("user_auth as uaucrb on uaucrb.user_auth_id = uau.created_by");

        }

        if (aliasTables.contains("uauupb")) {

            sql.LEFT_OUTER_JOIN("user_auth as uauupb on uauupb.user_auth_id = uau.updated_by");

        }

        // WHERE

        sql.WHERE("uau.visible_status = 1", "uau.deleted_status = 0");

        if (userPositionIds != null && !userPositionIds.isEmpty()) {

            String strCondition = sqlUtil.setQueryConditionUniqueUUID(headers, userPositionIds, 1);
            sql.AND();
            sql.WHERE("uau.company_user_position_id" + strCondition);
        }

        if (userDepartmentIds != null && !userDepartmentIds.isEmpty()) {

            String strCondition = sqlUtil.setQueryConditionUniqueUUID(headers, userDepartmentIds, 1);
            sql.AND();
            sql.WHERE("uau.company_user_department_id" + strCondition);
        }

        if (accountNumbers != null && !accountNumbers.isEmpty()) {

            String strCondition = sqlUtil.setQueryConditionUniqueString(headers, accountNumbers);
            sql.AND();
            sql.WHERE("lower(uau.account_number)" + strCondition);
        }

        if (usernames != null && !usernames.isEmpty()) {

            String strCondition = sqlUtil.setQueryConditionUniqueString(headers, usernames);
            sql.AND();
            sql.WHERE("lower(uau.username)" + strCondition);
        }

        if (operationActiveStatus != null) {
            sql.AND();
            sql.WHERE("(" +
                    "case " +
                    "   when (uau.operation_active_at <= now() and (uau.operation_expire_at > now( ) or uau.operation_expire_at is null)) " +
                    "       then 1 " +
                    "   else 0 " +
                    "end" +
                    ") = " + operationActiveStatus
            );
        }

        if (activeStatus != null) {
            sql.AND();
            sql.WHERE("(" +
                    "case " +
                    "   when (uau.active_at <= now() and (uau.expire_at > now( ) or uau.expire_at is null)) and uau.enable_status = 1 and uau.deleted_status = 0 " +
                    "       then 1 " +
                    "   else 0 " +
                    "end" +
                    ") = " + activeStatus
            );
        }

        if (enableStatus != null) {
            sql.AND();
            sql.WHERE("uau.enable_status = " + enableStatus);
        }

        // Global Search ( Only Primary Table and Indexer )
        if (StringUtils.isNotBlank(search)) {

            String strCondition = sqlUtil.setQueryCondition(headers, search.trim().toLowerCase());
            sql.AND();
            sql.WHERE("(" +
                    "lower(uau.username)" + strCondition +
                    "or lower(uau.account_number)" + strCondition +
                    "or lower(uau.full_name)" + strCondition +
                    ")"
            );
        }

        return sql;
    }

    private SQL listingSqlStatement(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting, boolean isCount) {

        // FIELDS
        List<String> queryFields = new ArrayList<>(fields);

        // BUILDER
        SQL sql = listingSqlBuilder(headers, filter, fields);

        // SELECT
        sql.SELECT(String.join(",", queryFields));

        // GROUP BY
//        sql = !isCount ? sqlUtil.groupBy(sql) : sql;

        // SORTING
        sql = !isCount ? sqlUtil.orderBy(sql, sorting, "uau.user_auth_id") : sql;

        // PAGINATE
        if (!isCount) {

            int pageNum = (int) filter.get("pageNum");
            int pageSize = (int) filter.get("pageSize");

            if (pageSize > 0) {

                sql.LIMIT(pageSize);
                sql.OFFSET((long) (pageNum - 1) * pageSize);
            }
        }

        return sql;
    }

    private SQL listingExportSqlStatement(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {

        // FIELDS
        List<String> queryFields = new ArrayList<>(fields);

        // BUILDER
        SQL sql = listingSqlBuilder(headers, filter, fields);

        // SELECT
        sql.SELECT(String.join(",", queryFields));

        // GROUP BY
        sql = sqlUtil.groupBy(sql);

        // SORTING
        sql = sqlUtil.orderBy(sql, sorting, "uau.user_auth_id");

        // LIMIT
        int pageSize = (int) filter.get("pageSize");
        if (pageSize > 0) {
            sql.LIMIT(pageSize);
        }

        return sql;
    }

    private SQL listingExportSqlStatement(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting, boolean isCount) {

        // FIELDS
        List<String> queryFields = new ArrayList<>(fields);

        // BUILDER
        SQL sql = listingSqlBuilder(headers, filter, fields);

        // SELECT
        sql.SELECT(String.join(",", queryFields));

        // GROUP BY
        sql = !isCount ? sqlUtil.groupBy(sql) : sql;

        // SORTING
        sql = !isCount ? sqlUtil.orderBy(sql, sorting, "uau.user_auth_id") : sql;


        return sql;
    }

    @Override
    public Integer countListing(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {

        String sql = listingSqlStatement(headers, filter, fields, sorting, true).toString();
        return sqlUtil.recordCountAble(sql);
    }

    @Override
    public List<Map<String, Object>> getList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {

        String sql = listingSqlStatement(headers, filter, fields, sorting, false).toString();
        return jdbcTemplate.query(sql, listMapper(headers, fields));
    }

    @Override
    public List<Map<String, Object>> export(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {

        String sql = listingExportSqlStatement(headers, filter, fields, sorting).toString();
        return jdbcTemplate.queryForList(sql);
    }

    @Override
    public Map<String, Object> getDetailByUserAuthId(Headers headers, UUID userAuthId) {

        SQL sql = new SQL();

        sql.FROM("user_auth as uau");
        sql.WHERE("uau.user_auth_id" + appUtil.uuidToStringWithQuote(userAuthId));
        sql.WHERE("uau.deleted_status = 0");

        sql.SELECT("uau.user_auth_id");
        sql.SELECT("uau.account_number");
        sql.SELECT("uau.staff_id");
        sql.SELECT("uau.username");
        sql.SELECT("uau.first_name");
        sql.SELECT("uau.last_name");
        sql.SELECT("uau.full_name");
        sql.SELECT("uau.gender");
        sql.SELECT("uau.contact_phone");
        sql.SELECT("uau.tl_chat_secret_id");
        sql.SELECT("uau.profile_image_id");
        sql.SELECT("uau.operation_active_at");
        sql.SELECT("uau.operation_expire_at");
        sql.SELECT("uau.active_at");
        sql.SELECT("uau.expire_at");
        sql.SELECT("uau.force_change_password");
        sql.SELECT("uau.password_expire_in_second");
        sql.SELECT("uau.password_expire_at");
        sql.SELECT("uau.allow_change_password");
        sql.SELECT("uau.last_change_password_at");
        sql.SELECT("uau.enable_status");

        sql.SELECT("uau.company_user_position_id");
        sql.SELECT("uau.company_user_department_id");

        sql.SELECT("uau.created_by");
        sql.SELECT("uau.created_at");
        sql.SELECT("uau.updated_by");
        sql.SELECT("uau.updated_at");

        RowMapper<Map<String, Object>> mapper = (rs, rowNum) -> {

            Map<String, Object> objMap = new LinkedHashMap<>();

            objMap.put("userAuthId", appUtil.hasColumn(rs, "user_auth_id"));
            objMap.put("accountNumber", appUtil.hasColumn(rs, "account_number"));
            objMap.put("staffId", appUtil.hasColumn(rs, "staff_id"));
            objMap.put("username", appUtil.hasColumn(rs, "username"));
            objMap.put("firstName", appUtil.hasColumn(rs, "first_name"));
            objMap.put("lastName", appUtil.hasColumn(rs, "last_name"));
            objMap.put("fullName", appUtil.hasColumn(rs, "full_name"));
            objMap.put("gender", appUtil.hasColumn(rs, "gender"));
            objMap.put("contactPhone", appUtil.hasColumn(rs, "contact_phone"));
            objMap.put("tlChatSecretId", appUtil.hasColumn(rs, "tl_chat_secret_id"));
            objMap.put("profileImage", userAuthUtil.getSelectionByFileManagerId(headers, (UUID) appUtil.hasColumn(rs, "profile_image_id"), false));
            objMap.put("operationActiveAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "operation_active_at")));
            objMap.put("operationExpireAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "operation_expire_at")));
            objMap.put("activeAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "active_at")));
            objMap.put("expireAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "expire_at")));
            objMap.put("forceChangePassword", appUtil.hasColumn(rs, "force_change_password") != null ? appUtil.hasColumn(rs, "force_change_password") : 0);
            objMap.put("passwordNeverExpire", appUtil.hasColumn(rs, "password_expire_at") != null ? 0 : 1);

            objMap.put("passwordExpireInSecond", appUtil.hasColumn(rs, "password_expire_in_second"));
            objMap.put("passwordExpireAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "password_expire_at")));
            objMap.put("allowChangePassword", appUtil.hasColumn(rs, "allow_change_password") != null ? appUtil.hasColumn(rs, "allow_change_password") : 0);
            objMap.put("lastChangePasswordAt", appUtil.hasColumn(rs, "last_change_password_at"));
            objMap.put("enableStatus", appUtil.hasColumn(rs, "enable_status"));

            objMap.put("userPosition", userAuthUtil.getSelectionByUserPositionId(headers, (UUID) appUtil.hasColumn(rs, "company_user_position_id"), false));
            objMap.put("userDepartment", userAuthUtil.getSelectionByUserDepartmentId(headers, (UUID) appUtil.hasColumn(rs, "company_user_department_id"), false));

            // created info
            objMap.put("createdBy", userAuthUtil.getSelectionByUserAuthId(headers, (UUID) appUtil.hasColumn(rs, "created_by"), false));
            objMap.put("createdAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "created_at")));

            // updated info
            objMap.put("updatedBy", userAuthUtil.getSelectionByUserAuthId(headers, (UUID) appUtil.hasColumn(rs, "updated_by"), false));
            objMap.put("updatedAt", appUtil.utcToLocalDateTime(headers.getTimezone(), appUtil.hasColumn(rs, "updated_at")));

            if (authorityUtil.verify(headers, List.of("DTLUAU"), 0)) {
                objMap.put("userAuthSystemRoles", userAuthSystemRoleUtil.getSelectionListByUserAuthId(headers, (UUID) appUtil.hasColumn(rs, "user_auth_id")));
                objMap.put("userAuthSystemRoleAuthorityExtends", userAuthSystemRoleAuthorityExtendUtil.getSelectionListByUserAuthId(headers, (UUID) appUtil.hasColumn(rs, "user_auth_id")));
            }

            return objMap;
        };

        try {

            return jdbcTemplate.queryForObject(sql.toString(), mapper);

        } catch (Exception e) {

            return null;
        }
    }

    @Override
    public Map<String, Object> getProfileByUsername(Headers headers, String username, Boolean isCheckedExist) {

        String sql = new SQL() {{
            SELECT("*");
            FROM("user_auth as uau");
            WHERE("uau.username = '" + username + "'");
        }}.toString();

        RowMapper<Map<String, Object>> mapper = (rs, rowNum) -> {

            Map<String, Object> objMap = new LinkedHashMap<>();
            objMap.put("userAuthId", appUtil.hasColumn(rs,"user_auth_id"));
            objMap.put("accountNumber", appUtil.hasColumn(rs,"account_number"));
            objMap.put("staffId", appUtil.hasColumn(rs,"staff_id"));
            objMap.put("username", appUtil.hasColumn(rs,"username"));
            objMap.put("fullName", appUtil.hasColumn(rs,"full_name"));
            objMap.put("firstName", appUtil.hasColumn(rs,"first_name"));
            objMap.put("lastName", appUtil.hasColumn(rs,"last_name"));
            objMap.put("gender", appUtil.hasColumn(rs,"gender"));
            objMap.put("contactPhone", appUtil.hasColumn(rs,"contact_phone"));
            objMap.put("tlChatSecretId", appUtil.hasColumn(rs,"tl_chat_secret_id"));
            objMap.put("forceChangePassword", appUtil.hasColumn(rs,"force_change_password"));

            return objMap;
        };

        try {

            return jdbcTemplate.queryForObject(sql, mapper);

        } catch (Exception e) {

            if (Boolean.TRUE.equals(isCheckedExist)) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, msgLocaleUtil.setMessage(headers.getRequest(), "USERNAME_NOT_FOUND"));
            }

            return null;
        }
    }

    @Override
    public Map<String, Object> getAuthProfileByUsername(Headers headers, String username, Boolean isCheckedExist) {
        String sql = new SQL() {{

            SELECT("*");

            FROM("user_auth as uau");

            WHERE("uau.username = '" + username + "'");

            AND();
            WHERE("uau.enable_status = 1",
                    "uau.deleted_status = 0"
            );
        }}.toString();

        RowMapper<Map<String, Object>> mapper = (rs, rowNum) -> {

            LocalDateTime now = LocalDateTime.now();

            Integer passwordExpireIn = appUtil.hasColumn(rs, "password_expire_in_second") != null ? (Integer) appUtil.hasColumn(rs, "password_expire_in_second") : null;
            LocalDateTime passwordExpireAt = appUtil.hasColumn(rs, "password_expire_at") != null ? localDateTimePassValue(appUtil.hasColumn(rs, "password_expire_at")) : null;

            boolean isNeverExpire = passwordExpireAt == null && passwordExpireIn == null;
            int passwordExpired = (!isNeverExpire && (passwordExpireAt != null && passwordExpireAt.isBefore(now))) ? 1 : 0;

            Map<String, Object> objMap = new LinkedHashMap<>();
            objMap.put("authId", appUtil.hasColumn(rs, "user_auth_id"));
            objMap.put("forceChangePassword", appUtil.hasColumn(rs, "force_change_password"));
            objMap.put("passwordExpired", passwordExpired);
            objMap.put("tlChatSecretId", appUtil.hasColumn(rs, "tl_chat_secret_id"));

            if ((Integer) objMap.get("forceChangePassword") == 0 && passwordExpired == 0) {

                objMap.put("accountNumber", appUtil.hasColumn(rs, "account_number"));
                objMap.put("staffId", appUtil.hasColumn(rs, "staff_id"));
                objMap.put("username", appUtil.hasColumn(rs, "username"));
                objMap.put("fullName", appUtil.hasColumn(rs, "full_name"));
                objMap.put("firstName", appUtil.hasColumn(rs, "first_name"));
                objMap.put("lastName", appUtil.hasColumn(rs, "last_name"));
                objMap.put("gender", appUtil.hasColumn(rs, "gender"));
                objMap.put("contactPhone", appUtil.hasColumn(rs, "contact_phone"));
            }

            return objMap;
        };

        try {
            return jdbcTemplate.queryForObject(sql, mapper);
        } catch (Exception e) {
            if (Boolean.TRUE.equals(isCheckedExist)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, msgLocaleUtil.setMessage(headers.getRequest(), "USERNAME_NOT_FOUND"));
            }
            return null;
        }
    }
}
