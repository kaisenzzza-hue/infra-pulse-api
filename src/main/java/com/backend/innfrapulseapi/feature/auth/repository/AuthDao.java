package com.backend.innfrapulseapi.feature.auth.repository;

import com.backend.innfrapulseapi.base.Headers;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Ported from monolith app/auth/repository/AuthDao.java.
 *
 * The monolith used this DAO from the Spring Security UserDetailsService. The identity-service
 * has no spring-security-core (and therefore no UserDetailsService / DaoAuthenticationProvider),
 * so the very same "select the user by username" query is kept here and is used by the
 * login / re-login / profile flows of the auth feature.
 *
 * The remaining methods replace the monolith calls into UserAuthDao / UserAuthLoginDao /
 * UserAuthLoginHistoryDao so that the auth feature stays self contained and does not depend on
 * packages owned by other workers. The SQL is identical to the monolith one.
 */
public interface AuthDao {

    Map<String, Object> getByUsername(Headers headers, String username, Boolean isCheckedExist);

    Map<String, Object> getUserAuthById(Headers headers, UUID userAuthId);

    Map<String, Object> getProfileByUserAuthId(Headers headers, UUID userAuthId);

    Map<String, Object> getLoginProfileByUserAuthId(Headers headers, UUID userAuthId);

    Integer updatePassword(Headers headers, UUID userAuthId, String password, LocalDateTime passwordExpireAt);

    Integer updateLastLoginAt(Headers headers, UUID userAuthId, LocalDateTime lastLoginAt);

    UUID findDeviceIdByNotificationDeviceToken(Headers headers, String notificationDeviceToken);

    Integer insertLoginHistory(Headers headers, UUID userAuthId, UUID userAuthDeviceId, String authToken,
                                LocalDateTime authActiveAt, LocalDateTime logInAt, String ipAddress,
                                Double latitude, Double longitude);

    Integer logoutLoginHistory(Headers headers, String authToken, UUID deletedBy);

    Integer deleteLoginHistoryByUserAuthId(Headers headers, UUID userAuthId);

    Integer deleteLoginHistoryByUserAuthDeviceIds(Headers headers, List<UUID> userAuthDeviceIds);

    List<Map<String, Object>> selectDeviceActiveList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting);

    Integer recordCountDeviceActiveList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting);
}
