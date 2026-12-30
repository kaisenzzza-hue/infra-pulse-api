package com.backend.innfrapulseapi.util;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.feature.userAuth.model.UserAuth;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Ported from monolith util/AuthUtil.java (NOT app/auth/util/AuthUtil.java).
 *
 * Adaptations:
 *  - The monolith resolved the current user through Spring Security's SecurityContextHolder.
 *    The identity-service has no spring-security-core on the classpath, the current user is
 *    resolved from the JWT access token carried by the headers instead.
 *  - The monolith mapped the DAO profile map onto the UserAuth model with AppUtil.mapToModel().
 *    The identity-service AppUtil has no such method, so the conversion is done here with a
 *    private Jackson based helper (same behaviour: unknown properties are ignored).
 */
@Component
@RequiredArgsConstructor
public class AuthUtil {

    private final AppUtil appUtil;
    private final JdbcTemplate jdbcTemplate;
    private final JwtUtil jwtUtil;

    private final ObjectMapper objectMapper = new ObjectMapper()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    public UserAuth getInfo(Headers headers) {

        if (headers == null) {
            return null;
        }

        // The header already carries the authenticated user when the request was authorized.
        if (headers.getOperatedBy() != null) {
            return headers.getOperatedBy();
        }

        UUID userAuthId = resolveUserAuthId(headers);

        if (userAuthId == null) {
            return null;
        }

        Map<String, Object> profile = getProfileByUserAuthId(userAuthId);

        if (profile == null) {
            return null;
        }

        return mapToModel(profile, UserAuth.class);
    }

    public Boolean checkTokenValid(String token) {

        if (token == null || token.isBlank()) {
            return false;
        }

        // The identity-service stores the token hashed (see HeaderUtil / TokenValidInterceptor).
        String hashedToken = appUtil.generateHmacSHA256Hex(token);

        String sql = "select exists (select ual.user_auth_login_id from user_auth_login as ual " +
                "where ual.auth_token = ? " +
                "and ual.log_out_at is null " +
                "and ual.visible_status = 1 " +
                "and ual.enable_status = 1 " +
                "and ual.deleted_status = 0) as is_record_exist";

        try {
            Boolean result = jdbcTemplate.queryForObject(sql, Boolean.class, hashedToken);
            return Boolean.TRUE.equals(result);
        } catch (Exception e) {
            return false;
        }
    }

    public Map<String, Object> checkUserAvailable(String username) {

        String sql = "select uau.* " +
                "from user_auth as uau " +
                "where uau.username = ? " +
                "and uau.visible_status = 1 " +
                "and uau.enable_status = 1 " +
                "and uau.deleted_status = 0";

        return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> {

            Map<String, Object> objMap = new LinkedHashMap<>();
            objMap.put("userAuthId", appUtil.hasColumn(rs, "user_auth_id"));

            return objMap;
        }, username);
    }

    private Map<String, Object> getProfileByUserAuthId(UUID userAuthId) {

        String sql = "select uau.* from user_auth as uau where uau.user_auth_id = ?";

        try {
            return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> {

                Map<String, Object> objMap = new LinkedHashMap<>();
                objMap.put("userAuthId", appUtil.hasColumn(rs, "user_auth_id"));
                objMap.put("accountNumber", appUtil.hasColumn(rs, "account_number"));
                objMap.put("staffId", appUtil.hasColumn(rs, "staff_id"));
                objMap.put("username", appUtil.hasColumn(rs, "username"));
                objMap.put("fullName", appUtil.hasColumn(rs, "full_name"));
                objMap.put("firstName", appUtil.hasColumn(rs, "first_name"));
                objMap.put("lastName", appUtil.hasColumn(rs, "last_name"));
                objMap.put("gender", appUtil.hasColumn(rs, "gender"));
                objMap.put("contactPhone", appUtil.hasColumn(rs, "contact_phone"));
                objMap.put("forceChangePassword", appUtil.hasColumn(rs, "force_change_password"));

                return objMap;
            }, userAuthId);
        } catch (Exception e) {
            return null;
        }
    }

    private <T> T mapToModel(Map<String, Object> map, Class<T> valueType) {
        return objectMapper.convertValue(map, valueType);
    }

    private UUID resolveUserAuthId(Headers headers) {

        if (headers.getAccessToken() == null || headers.getAccessToken().isBlank()) {
            return null;
        }

        try {
            return jwtUtil.extractUserAuthId(headers.getAccessToken());
        } catch (Exception e) {
            return null;
        }
    }
}
