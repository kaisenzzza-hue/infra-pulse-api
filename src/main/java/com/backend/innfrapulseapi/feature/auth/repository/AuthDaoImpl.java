package com.backend.innfrapulseapi.feature.auth.repository;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.feature.userAuthSystemRole.util.UserAuthSystemRoleUtil;
import com.backend.innfrapulseapi.feature.userAuthSystemRoleAuthorityExtend.util.UserAuthSystemRoleAuthorityExtendUtil;
import com.backend.innfrapulseapi.util.AppUtil;
import com.backend.innfrapulseapi.util.AuthorityUtil;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
import com.backend.innfrapulseapi.util.SqlUtil;
import lombok.RequiredArgsConstructor;
import org.apache.ibatis.jdbc.SQL;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Ported from monolith app/auth/repository/AuthDaoImpl.java.
 *
 * The monolith resolved the credentials through Spring Security
 * (UserDetailsServiceImpl -> AuthDao.getByUsername -> CustomUserDetail ->
 * DaoAuthenticationProvider). The identity-service has no spring-security-core, so the same
 * "user_auth by username" query is executed here and the credential check is done with the
 * identity-service PasswordUtil (BCrypt) inside the auth service.
 *
 * The extra methods (profile, session history, device list) replace the monolith calls into
 * UserAuthDao / UserAuthLoginHistoryDao / UserAuthLoginDao so that the auth feature does not
 * depend on packages owned by other workers. The SQL is identical to the monolith one.
 */
@Repository
@RequiredArgsConstructor
public class AuthDaoImpl implements AuthDao {

    private final AppUtil appUtil;
    private final SqlUtil sqlUtil;
    private final JdbcTemplate jdbcTemplate;
    private final MsgLocaleUtil msgLocaleUtil;
    private final UserAuthSystemRoleUtil systemRoleUtil;
    private final UserAuthSystemRoleAuthorityExtendUtil systemRoleAuthorityExtendUtil;
    private final AuthorityUtil authorityUtil;

    private RowMapper<Map<String, Object>> userAuthMapper() {
        return (rs, rowNum) -> {

            Map<String, Object> objMap = new LinkedHashMap<>();
            objMap.put("userAuthId", appUtil.hasColumn(rs, "user_auth_id"));
            objMap.put("username", appUtil.hasColumn(rs, "username"));
            objMap.put("accountNumber", appUtil.hasColumn(rs, "account_number"));
            objMap.put("forceChangePassword", appUtil.hasColumn(rs, "force_change_password"));
            objMap.put("allowChangePassword", appUtil.hasColumn(rs, "allow_change_password"));
            objMap.put("passwordExpireInSecond", appUtil.hasColumn(rs, "password_expire_in_second"));
            objMap.put("passwordExpireAt", appUtil.hasColumn(rs, "password_expire_at"));
            objMap.put("lastChangePasswordAt", appUtil.hasColumn(rs, "last_change_password_at"));
            objMap.put("lastLoginAt", appUtil.hasColumn(rs, "last_login_at"));
            objMap.put("activatedLoginAt", appUtil.hasColumn(rs, "activated_login_at"));
            objMap.put("operationActiveAt", appUtil.hasColumn(rs, "operation_active_at"));
            objMap.put("operationExpireAt", appUtil.hasColumn(rs, "operation_expire_at"));
            objMap.put("activeAt", appUtil.hasColumn(rs, "active_at"));
            objMap.put("expireAt", appUtil.hasColumn(rs, "expire_at"));
            objMap.put("operationStatus", appUtil.hasColumn(rs, "operation_status"));
            objMap.put("visibleStatus", appUtil.hasColumn(rs, "visible_status"));
            objMap.put("enableStatus", appUtil.hasColumn(rs, "enable_status"));
            objMap.put("deletedStatus", appUtil.hasColumn(rs, "deleted_status"));
            objMap.put("staffId", appUtil.hasColumn(rs, "staff_id"));
            objMap.put("firstName", appUtil.hasColumn(rs, "first_name"));
            objMap.put("lastName", appUtil.hasColumn(rs, "last_name"));
            objMap.put("fullName", appUtil.hasColumn(rs, "full_name"));
            objMap.put("gender", appUtil.hasColumn(rs, "gender"));
            objMap.put("contactPhone", appUtil.hasColumn(rs, "contact_phone"));
            objMap.put("tlChatSecretId", appUtil.hasColumn(rs, "tl_chat_secret_id"));
            objMap.put("profileImageId", appUtil.hasColumn(rs, "profile_image_id"));
            objMap.put("createdById", appUtil.hasColumn(rs, "created_by"));
            objMap.put("createdAt", appUtil.hasColumn(rs, "created_at"));
            objMap.put("updatedById", appUtil.hasColumn(rs, "updated_by"));
            objMap.put("updatedAt", appUtil.hasColumn(rs, "updated_at"));
            objMap.put("userPositionId", appUtil.hasColumn(rs, "company_user_position_id"));
            objMap.put("userDepartmentId", appUtil.hasColumn(rs, "company_user_department_id"));

            return objMap;
        };
    }

    private Map<String, Object> selectionMap(String table, String idColumn, String idColumnLabel, UUID id, Map<String, String> columnLabels) {

        if (id == null) {
            return null;
        }

        String sql = "select * from " + table + " where " + idColumn + " = ?";

        List<Map<String, Object>> list = jdbcTemplate.query(sql, (rs, rowNum) -> {
            Map<String, Object> objMap = new LinkedHashMap<>();
            objMap.put(idColumnLabel, appUtil.hasColumn(rs, idColumn));
            for (Map.Entry<String, String> column : columnLabels.entrySet()) {
                objMap.put(column.getValue(), appUtil.hasColumn(rs, column.getKey()));
            }
            return objMap;
        }, id);

        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public Map<String, Object> getByUsername(Headers headers, String username, Boolean isCheckedExist) {

        String sql = new SQL() {{
            SELECT("*");
            FROM("user_auth");
            WHERE("username = ?");
        }}.toString();

        // The credential check needs the stored hash, so the password is read here only.
        // It is never returned to a client: the profile / auth payload of the login response
        // is built from getProfileByUserAuthId, which does not map the password column.
        RowMapper<Map<String, Object>> baseMapper = userAuthMapper();

        RowMapper<Map<String, Object>> credentialMapper = (rs, rowNum) -> {
            Map<String, Object> objMap = baseMapper.mapRow(rs, rowNum);
            objMap.put("password", appUtil.hasColumn(rs, "password"));
            return objMap;
        };

        List<Map<String, Object>> list = jdbcTemplate.query(sql, credentialMapper, username);

        if (list.isEmpty()) {
            if (Boolean.TRUE.equals(isCheckedExist)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Username doesn't exist!");
            }
            return null;
        }

        return list.get(0);
    }

    @Override
    public Map<String, Object> getUserAuthById(Headers headers, UUID userAuthId) {

        String sql = new SQL() {{
            SELECT("*");
            FROM("user_auth");
            WHERE("user_auth_id = ?");
        }}.toString();

        List<Map<String, Object>> list = jdbcTemplate.query(sql, userAuthMapper(), userAuthId);

        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public Map<String, Object> getProfileByUserAuthId(Headers headers, UUID userAuthId) {
        Map<String, Object> user = getUserAuthById(headers, userAuthId);
        if (user == null || Integer.valueOf(1).equals(user.get("deletedStatus"))) {
            return null;
        }

        Map<String, Object> profile = new LinkedHashMap<>();
        for (String field : List.of("userAuthId", "accountNumber", "staffId", "username",
                "firstName", "lastName", "fullName", "gender", "contactPhone", "tlChatSecretId")) {
            profile.put(field, user.get(field));
        }
        profile.put("profileImage", profileSelection(headers, "file_manager", "file_manager_id", "fileManagerId",
                (UUID) user.get("profileImageId"), Map.of(
                        "file_title", "fileTitle", "file_url", "fileUrl", "thumbnail_url", "thumbnailUrl",
                        "file_type", "fileType", "file_extension", "fileExtension")));
        for (String field : List.of("operationActiveAt", "operationExpireAt", "activeAt", "expireAt")) {
            profile.put(field, appUtil.utcToLocalDateTime(headers.getTimezone(), user.get(field)));
        }
        profile.put("forceChangePassword", user.get("forceChangePassword") == null ? 0 : user.get("forceChangePassword"));
        profile.put("passwordNeverExpire", user.get("passwordExpireAt") == null ? 1 : 0);
        profile.put("passwordExpireInSecond", user.get("passwordExpireInSecond"));
        profile.put("passwordExpireAt", appUtil.utcToLocalDateTime(headers.getTimezone(), user.get("passwordExpireAt")));
        profile.put("allowChangePassword", user.get("allowChangePassword") == null ? 0 : user.get("allowChangePassword"));
        profile.put("lastChangePasswordAt", user.get("lastChangePasswordAt"));
        profile.put("enableStatus", user.get("enableStatus"));

        profile.put("userPosition", profileSelection(headers, "company_user_position", "company_user_position_id", "userPositionId",
                (UUID) user.get("userPositionId"), Map.of(
                        "company_user_position_code", "userPositionCode", "user_position_title", "userPositionTitle")));
        profile.put("userDepartment", profileSelection(headers, "company_user_department", "company_user_department_id", "userDepartmentId",
                (UUID) user.get("userDepartmentId"), Map.of(
                        "company_user_department_code", "userDepartmentCode", "user_department_title", "userDepartmentTitle")));
        Map<String, String> auditUserColumns = Map.of("username", "username", "full_name", "fullName");
        profile.put("createdBy", profileSelection(headers, "user_auth", "user_auth_id", "userAuthId", (UUID) user.get("createdById"), auditUserColumns));
        profile.put("createdAt", appUtil.utcToLocalDateTime(headers.getTimezone(), user.get("createdAt")));
        profile.put("updatedBy", profileSelection(headers, "user_auth", "user_auth_id", "userAuthId", (UUID) user.get("updatedById"), auditUserColumns));
        profile.put("updatedAt", appUtil.utcToLocalDateTime(headers.getTimezone(), user.get("updatedAt")));
        if (authorityUtil.verify(headers, List.of("DTLUAU"), 0)) {
            profile.put("userAuthSystemRoles", systemRoleUtil.getSelectionListByUserAuthId(headers, userAuthId));
            profile.put("userAuthSystemRoleAuthorityExtends", systemRoleAuthorityExtendUtil.getSelectionListByUserAuthId(headers, userAuthId));
        }
        return profile;
    }

    private Map<String, Object> profileSelection(Headers headers, String table, String idColumn,
                                                String idLabel, UUID id, Map<String, String> columnLabels) {
        if (id == null) {
            return null;
        }
        // Table and column names are internal constants; request values are bound parameters.
        String titleColumn = switch (table) {
            case "company_user_position" -> "user_position_title";
            case "company_user_department" -> "user_department_title";
            default -> null;
        };
        String sql = "select b.*";
        List<Object> args = new ArrayList<>();
        if (titleColumn != null) {
            sql += ", coalesce(t." + titleColumn + ", b." + titleColumn + ") as profile_title";
        }
        sql += " from " + table + " b";
        if (titleColumn != null) {
            sql += " left join " + table + "_title t on t." + idColumn + " = b." + idColumn
                    + " and t.lang = ? and t.enable_status = 1 and t.deleted_status = 0";
            args.add(headers.getLanguage());
        }
        sql += " where b." + idColumn + " = ? and b.deleted_status = 0";
        args.add(id);
        if ("company_user_department".equals(table)) {
            sql += " and b.enable_status = 1";
        }
        List<Map<String, Object>> rows = jdbcTemplate.query(sql, (rs, rowNum) -> {
            Map<String, Object> selection = new LinkedHashMap<>();
            selection.put(idLabel, appUtil.hasColumn(rs, idColumn));
            for (Map.Entry<String, String> column : columnLabels.entrySet()) {
                selection.put(column.getValue(), appUtil.hasColumn(rs,
                        column.getKey().equals(titleColumn) ? "profile_title" : column.getKey()));
            }
            return selection;
        }, args.toArray());
        return rows.isEmpty() ? null : rows.get(0);
    }

    @Override
    public Map<String, Object> getLoginProfileByUserAuthId(Headers headers, UUID userAuthId) {
        Map<String, Object> user = getUserAuthById(headers, userAuthId);
        if (user == null) {
            return null;
        }

        Object expiration = user.get("passwordExpireAt");
        LocalDateTime passwordExpireAt = expiration == null ? null
                : LocalDateTime.parse(expiration.toString().replace(' ', 'T'));

        Map<String, Object> auth = new LinkedHashMap<>();
        auth.put("authId", user.get("userAuthId"));
        auth.put("forceChangePassword", user.get("forceChangePassword") == null ? 0 : user.get("forceChangePassword"));
        auth.put("passwordExpired", passwordExpireAt != null && !passwordExpireAt.isAfter(LocalDateTime.now()) ? 1 : 0);
        for (String field : List.of("accountNumber", "staffId", "username", "fullName",
                "firstName", "lastName", "gender", "contactPhone", "tlChatSecretId")) {
            auth.put(field, user.get(field));
        }

        return auth;
    }

    @Override
    public Integer updatePassword(Headers headers, UUID userAuthId, String password, LocalDateTime passwordExpireAt) {

        String sql = "update user_auth " +
                "set password = ?, " +
                "force_change_password = 0, " +
                "last_change_password_at = now(), " +
                "password_expire_at = ? " +
                "where user_auth_id = ?";

        return jdbcTemplate.update(sql, password, passwordExpireAt, userAuthId);
    }

    @Override
    public Integer updateLastLoginAt(Headers headers, UUID userAuthId, LocalDateTime lastLoginAt) {

        String sql = "update user_auth set last_login_at = ? where user_auth_id = ?";

        return jdbcTemplate.update(sql, lastLoginAt, userAuthId);
    }

    @Override
    public UUID findDeviceIdByNotificationDeviceToken(Headers headers, String notificationDeviceToken) {

        String sql = "select device_id from device " +
                "where notification_device_token = ? " +
                "and enable_status = 1 " +
                "and deleted_status = 0 " +
                "limit 1";

        List<UUID> list = jdbcTemplate.query(sql, (rs, rowNum) -> (UUID) rs.getObject("device_id"), notificationDeviceToken);

        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public Integer insertLoginHistory(Headers headers, UUID userAuthId, UUID userAuthDeviceId, String authToken,
                                       LocalDateTime authActiveAt, LocalDateTime logInAt, String ipAddress,
                                       Double latitude, Double longitude) {

        String sql = "insert into user_auth_login_history " +
                "(user_auth_login_history_id, user_auth_id, user_auth_device_id, auth_token_type, auth_token, " +
                "auth_active_at, log_in_at, ip_address, latitude, longitude, active_at, " +
                "operation_status, visible_status, enable_status, deleted_status) " +
                "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, now(), 1, 1, 1, 0)";

        return jdbcTemplate.update(sql, UUID.randomUUID(), userAuthId, userAuthDeviceId, "Bearer", authToken,
                authActiveAt, logInAt, ipAddress, latitude, longitude);
    }

    @Override
    public Integer logoutLoginHistory(Headers headers, String authToken, UUID userAuthId) {

        String sql = "update user_auth_login_history " +
                "set log_out_at = now(), " +
                "operation_status = 0, " +
                "visible_status = 0, " +
                "enable_status = 0, " +
                "deleted_status = 1, " +
                "deleted_at = now(), " +
                "deleted_by = ? " +
                "where auth_token = ? ";

        return jdbcTemplate.update(sql, userAuthId, authToken);
    }

    @Override
    public Integer deleteLoginHistoryByUserAuthId(Headers headers, UUID userAuthId) {

        String sql = "update user_auth_login_history " +
                "set operation_status = 0, " +
                "visible_status = 0, " +
                "enable_status = 0, " +
                "deleted_status = 1, " +
                "deleted_at = now(), " +
                "deleted_by = ? " +
                "where user_auth_id = ? " +
                "and deleted_status = 0";

        return jdbcTemplate.update(sql, userAuthId, userAuthId);
    }

    @Override
    public Integer deleteLoginHistoryByUserAuthDeviceIds(Headers headers, List<UUID> userAuthDeviceIds) {

        if (userAuthDeviceIds == null || userAuthDeviceIds.isEmpty()) {
            return 0;
        }

        String sql = "update user_auth_login_history " +
                "set operation_status = 0, " +
                "visible_status = 0, " +
                "enable_status = 0, " +
                "deleted_status = 1, " +
                "deleted_at = now() " +
                "where user_auth_device_id in (" + placeholders(userAuthDeviceIds.size()) + ") " +
                "and enable_status = 1 " +
                "and deleted_status = 0";

        List<Object> params = new ArrayList<>(userAuthDeviceIds);

        return jdbcTemplate.update(sql, params.toArray());
    }

    private String placeholders(int size) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < size; i++) {
            sb.append(i == 0 ? "?" : ", ?");
        }
        return sb.toString();
    }

    private String selectDeviceActiveListSql(Headers headers, Map<String, Object> filter, boolean isCount) {

        UUID userAuthId = (UUID) filter.get("userAuthId");

        SQL sql = new SQL();

        sql.SELECT("ual.user_auth_login_id");
        sql.SELECT("ual.user_auth_device_id");
        sql.SELECT("dvi.device_id");
        sql.SELECT("dvi.device_title");
        sql.SELECT("dvi.device_os_title");
        sql.SELECT("dvi.device_os_version");
        sql.SELECT("dvi.notification_platform");
        sql.SELECT("dvi.notification_device_token");
        sql.SELECT("ual.auth_active_at at time zone 'utc' at time zone '" + headers.getTimezone() + "' as auth_active_at");
        sql.SELECT("ual.log_in_at at time zone 'utc' at time zone '" + headers.getTimezone() + "' as log_in_at");
        sql.FROM("user_auth_login as ual");
        sql.JOIN("user_auth_device as uad on uad.user_auth_device_id = ual.user_auth_device_id");
        sql.JOIN("device as dvi on dvi.device_id = uad.device_id");

        if (userAuthId != null) {
            sql.WHERE("ual.user_auth_id" + appUtil.uuidToStringWithQuote(userAuthId));
        }

        sql.WHERE("ual.enable_status = 1", "ual.deleted_status = 0");
        sql.WHERE("uad.enable_status = 1", "uad.deleted_status = 0");

        if (!isCount) {
            sql.ORDER_BY("auth_active_at desc");

            int pageNum = (int) filter.get("pageNum");
            int pageSize = (int) filter.get("pageSize");

            if (pageSize > 0) {
                sql.LIMIT(pageSize);
                sql.OFFSET((long) (pageNum - 1) * pageSize);
            }
        }

        return sql.toString();
    }

    @Override
    public List<Map<String, Object>> selectDeviceActiveList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {

        String sql = selectDeviceActiveListSql(headers, filter, false);

        return jdbcTemplate.query(sql, (rs, rowNum) -> {

            Map<String, Object> objMap = new LinkedHashMap<>();

            Map<String, Object> objDeviceMap = new LinkedHashMap<>();
            objDeviceMap.put("deviceId", appUtil.hasColumn(rs, "device_id"));
            objDeviceMap.put("deviceTitle", appUtil.hasColumn(rs, "device_title"));
            objDeviceMap.put("deviceOsTitle", appUtil.hasColumn(rs, "device_os_title"));
            objDeviceMap.put("deviceOsVersion", appUtil.hasColumn(rs, "device_os_version"));
            objDeviceMap.put("notificationDeviceToken", appUtil.hasColumn(rs, "notification_device_token"));
            objDeviceMap.put("notificationPlatform", appUtil.hasColumn(rs, "notification_platform"));

            objMap.put("userAuthLoginId", appUtil.hasColumn(rs, "user_auth_login_id"));
            objMap.put("userAuthDeviceId", appUtil.hasColumn(rs, "user_auth_device_id"));
            objMap.put("device", objDeviceMap);
            objMap.put("authActiveAt", appUtil.hasColumn(rs, "auth_active_at"));
            objMap.put("logInAt", appUtil.hasColumn(rs, "log_in_at"));

            return objMap;
        });
    }

    @Override
    public Integer recordCountDeviceActiveList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {
        return sqlUtil.recordCountAble(selectDeviceActiveListSql(headers, filter, true));
    }
}
