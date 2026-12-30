package com.backend.innfrapulseapi.feature.auth.service;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.Paginate;
import com.backend.innfrapulseapi.feature.auth.model.ChangePasswordDto;
import com.backend.innfrapulseapi.feature.auth.model.LoginDto;
import com.backend.innfrapulseapi.feature.auth.model.ReLoginDto;
import com.backend.innfrapulseapi.feature.auth.repository.AuthDao;
import com.backend.innfrapulseapi.feature.device.model.Device;
import com.backend.innfrapulseapi.feature.device.repository.DeviceRepository;
import com.backend.innfrapulseapi.feature.userAuth.model.UserAuth;
import com.backend.innfrapulseapi.feature.userAuth.repository.UserAuthRepository;
import com.backend.innfrapulseapi.feature.userAuthDevice.model.UserAuthDevice;
import com.backend.innfrapulseapi.feature.userAuthDevice.repository.UserAuthDeviceRepository;
import com.backend.innfrapulseapi.feature.userAuthLogin.model.UserAuthLogin;
import com.backend.innfrapulseapi.feature.userAuthLogin.repository.UserAuthLoginRepository;
import com.backend.innfrapulseapi.feature.userAuthLoginHistory.model.UserAuthLoginHistory;
import com.backend.innfrapulseapi.feature.userAuthLoginHistory.repository.UserAuthLoginHistoryRepository;
import com.backend.innfrapulseapi.util.AppUtil;
import com.backend.innfrapulseapi.util.JwtUtil;
import io.jsonwebtoken.Claims;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
import com.backend.innfrapulseapi.util.PasswordUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Ported from monolith app/auth/service/AuthServiceImpl.java.
 *
 * Adaptations:
 *  - The monolith authenticated through Spring Security (DaoAuthenticationProvider for the
 *    password login, JwtAuthenticationProvider for the refresh-token login). The identity-service
 *    has no spring-security-core, so the credential check is done here with the identity-service
 *    PasswordUtil (BCrypt) and the tokens are minted by the identity-service JwtUtil.
 *  - The monolith issued the tokens with two JwtEncoders (RS256 access / RS512 refresh). The
 *    identity-service JwtUtil issues a symmetric access token and a refresh token, and the
 *    session row (user_auth_login) is what the TokenValidInterceptor looks up.
 *  - The token stored in user_auth_login.auth_token is the HMAC-SHA256-HEX of the raw access
 *    token, exactly like the monolith, so that TokenValidInterceptor / HeaderUtil resolve the
 *    session the same way.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final AppUtil appUtil;
    private final PasswordUtil passwordUtil;
    private final JwtUtil jwtUtil;
    private final MsgLocaleUtil msgLocaleUtil;
    private final AuthDao authDao;

    private final UserAuthRepository userAuthRepository;
    private final UserAuthDeviceRepository userAuthDeviceRepository;
    private final UserAuthLoginRepository userAuthLoginRepository;
    private final UserAuthLoginHistoryRepository userAuthLoginHistoryRepository;
    private final DeviceRepository deviceRepository;
    @Autowired(required = false)
    private org.springframework.data.redis.core.StringRedisTemplate stringRedisTemplate;
    private final org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    @Override
    @Transactional
    public Map<String, Object> login(Headers headers, LoginDto loginDto) {

        Map<String, Object> userAuthMap = authDao.getByUsername(headers, loginDto.username(), true);

        if (userAuthMap == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, msgLocaleUtil.setMessage(headers.getRequest(), "USERNAME_NOT_FOUND"));
        }

        // CREDENTIAL CHECK (BCrypt)
        String storedPassword = (String) userAuthMap.get("password");

        if (StringUtils.isBlank(storedPassword) || !passwordUtil.matches(loginDto.password(), storedPassword)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, msgLocaleUtil.setMessage(headers.getRequest(), "PASSWORD_INVALID"));
        }

        UUID userAuthId = (UUID) userAuthMap.get("userAuthId");

        UserAuth userAuth = userAuthRepository.findUserAuthByUserAuthId(userAuthId);

        if (userAuth == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, msgLocaleUtil.setMessage(headers.getRequest(), "USERNAME_NOT_FOUND"));
        }

        // ACCOUNT STATUS / EXPIRY CHECK
        checkAccountStatus(headers, userAuth);

        return authTokenBuilder(headers, userAuth, loginDto.latitude(), loginDto.longitude(), true);
    }

    @Override
    @Transactional
    public Map<String, Object> reLogin(Headers headers, ReLoginDto reLoginDto) {

        if (StringUtils.isBlank(reLoginDto.refreshToken())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, msgLocaleUtil.setMessage(headers.getRequest(), "UNAUTHORIZED"));
        }

        // VALIDATE THE REFRESH TOKEN
        UUID userAuthId;

        try {
            Claims claims = jwtUtil.parseToken(reLoginDto.refreshToken());

            // ONLY A REFRESH TOKEN CAN BE USED TO RE-LOGIN
            if (!"refresh".equals(claims.get("tokenType", String.class))) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, msgLocaleUtil.setMessage(headers.getRequest(), "UNAUTHORIZED"));
            }

            userAuthId = jwtUtil.extractUserAuthId(reLoginDto.refreshToken());
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, msgLocaleUtil.setMessage(headers.getRequest(), "UNAUTHORIZED"));
        }

        // THE REFRESH TOKEN MUST STILL BELONG TO A LIVE SESSION
        UserAuthLogin session = userAuthLoginRepository.findByRefreshToken(
                appUtil.generateHmacSHA256Hex(reLoginDto.refreshToken())
        );

        if (session == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, msgLocaleUtil.setMessage(headers.getRequest(), "UNAUTHORIZED"));
        }

        UserAuth userAuth = userAuthRepository.findUserAuthByUserAuthId(userAuthId);

        if (userAuth == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, msgLocaleUtil.setMessage(headers.getRequest(), "UNAUTHORIZED"));
        }

        checkAccountStatus(headers, userAuth);

        // THE PREVIOUS SESSION IS REPLACED BY THE NEW ONE
        return authTokenBuilder(headers, userAuth, null, null, false);
    }

    @Override
    @Transactional
    public void logout(Headers headers) {

        String hashedToken = appUtil.generateHmacSHA256Hex(headers.getAccessToken());

        // The logout endpoint is excluded from the token interceptor (as in the monolith), so
        // the caller may be anonymous. Deleting the session by its token is enough; the login
        // history is only closed when the caller could be resolved.
        userAuthLoginRepository.permanentDeleteByAuthToken(hashedToken);

        // The interceptor serves the session from the Redis cache before it looks at the
        // database, so the cache entry of the revoked token has to be dropped as well.
        // Without this the logged out token would stay valid until the cache entry expires.
        if (stringRedisTemplate != null) {
            try {
                stringRedisTemplate.delete("session:active:" + hashedToken);
            } catch (Exception e) {
                log.warn("Failed to delete session cache in Redis: {}", e.getMessage());
            }
        }

        if (headers.getOperatedBy() != null) {
            userAuthLoginHistoryRepository.logOutByAuthToken(hashedToken, headers.getOperatedBy().getUserAuthId());
        } else {
            userAuthLoginHistoryRepository.logOutByAuthToken(hashedToken, null);
        }
    }

    @Override
    public Map<String, Object> getProfile(Headers headers) {

        return authDao.getProfileByUserAuthId(headers, headers.getOperatedBy().getUserAuthId());
    }

    @Override
    @Transactional
    public Map<String, Object> changePasswordKeepLogin(Headers headers, ChangePasswordDto changePasswordDto) {

        UserAuth userAuth = userAuthRepository.findUserAuthByUserAuthId(headers.getOperatedBy().getUserAuthId());

        if (userAuth == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, msgLocaleUtil.setMessage(headers.getRequest(), "UNAUTHORIZED"));
        }

        return authTokenBuilder(headers, userAuth, changePasswordDto.latitude(), changePasswordDto.longitude(), false);
    }

    @Override
    @Transactional
    public void changePassword(Headers headers, ChangePasswordDto changePasswordDto, UserAuth userAuth) {

        // 3. CHANGE PASSWORD
        userAuth.setPassword(passwordUtil.encode(changePasswordDto.newPassword()));
        userAuth.setForceChangePassword(0);
        userAuth.setLastChangePasswordAt(LocalDateTime.now());

        if (userAuth.getPasswordExpireInSecond() != null && userAuth.getPasswordExpireInSecond() > 0) {
            userAuth.setPasswordExpireAt(LocalDateTime.now().plusSeconds(userAuth.getPasswordExpireInSecond()));
        } else {
            userAuth.setPasswordExpireAt(null);
        }

        userAuthRepository.save(userAuth);

        // 4. CHECK TERMINATE TOKEN
        if (changePasswordDto.terminateTokenStatus() != null && changePasswordDto.terminateTokenStatus() == 1) {
            revokeAllSessions(userAuth.getUserAuthId());
            userAuthLoginHistoryRepository.deleteByUserAuthId(userAuth.getUserAuthId(), headers.getOperatedBy().getUserAuthId());
        }
    }

    /**
     * Revokes every session of a user and drops the matching Redis cache entries, so that the
     * interceptor does not keep serving the revoked tokens from its cache.
     */
    private void revokeAllSessions(UUID userAuthId) {

        if (stringRedisTemplate != null) {
            try {
                java.util.Set<String> keys = stringRedisTemplate.keys("session:active:*");
                if (keys != null) {
                    for (String key : keys) {
                        Object value = stringRedisTemplate.opsForValue().get(key);
                        if (value != null && userAuthId.toString().equals(value.toString())) {
                            stringRedisTemplate.delete(key);
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("Failed to drop user sessions from Redis: {}", e.getMessage());
            }
        }

        userAuthLoginRepository.permanentDeleteByUserAuthId(userAuthId);
    }

    /**
     * Mints the access / refresh tokens, persists the session (user_auth_login) and the login
     * history (user_auth_login_history) and returns the payload of the login endpoint.
     *
     * @param isNewSession when true the current device session is removed before the new one is
     *                     created (the monolith behaviour for a username/password login); when
     *                     false the existing session is reused (re-login / change password).
     */
    private Map<String, Object> authTokenBuilder(Headers headers, UserAuth userAuth, Double latitude, Double longitude, boolean isNewSession) {

        String accessToken = jwtUtil.generateAccessToken(userAuth.getUserAuthId(), userAuth.getAccountNumber(), userAuth.getUsername());
        String refreshToken = jwtUtil.generateRefreshToken(userAuth.getUserAuthId(), userAuth.getAccountNumber());
        String hashedAccessToken = appUtil.generateHmacSHA256Hex(accessToken);

        // DEVICE
        Device device = resolveDevice(headers);

        // USER AUTH DEVICE
        UserAuthDevice userAuthDevice = resolveUserAuthDevice(headers, userAuth, device, isNewSession);

        // SESSION
        UserAuthLogin userAuthLogin = isNewSession ? null : userAuthLoginRepository.findByAuthToken(hashedAccessToken);

        if (userAuthLogin == null) {

            userAuthLogin = new UserAuthLogin();
            userAuthLogin.setUserAuthDevice(userAuthDevice);
            userAuthLogin.setActiveAt(headers.getOperatedAt());
            userAuthLogin.setOperationStatus(1);
            userAuthLogin.setVisibleStatus(1);
            userAuthLogin.setEnableStatus(1);
            userAuthLogin.setDeletedStatus(0);
        } else {
            userAuthLogin.setUpdatedAt(headers.getOperatedAt());
            userAuthLogin.setUpdatedBy(headers.getOperatedBy());
        }

        userAuthLogin.setUserAuth(userAuth);
        userAuthLogin.setAuthTokenType("Bearer");
        userAuthLogin.setAuthToken(hashedAccessToken);
        // The refresh token is stored hashed, exactly like the access token, so that a
        // leaked database row does not expose a usable credential.
        userAuthLogin.setRefreshToken(appUtil.generateHmacSHA256Hex(refreshToken));
        userAuthLogin.setFamilyId(userAuthLogin.getFamilyId() != null ? userAuthLogin.getFamilyId() : UUID.randomUUID());
        userAuthLogin.setRevokedAt(null);
        userAuthLogin.setExpiresAt(LocalDateTime.now().plusMinutes(jwtUtil.getAccessTokenTtlMinutes()));
        userAuthLogin.setAuthActiveAt(headers.getOperatedAt());
        userAuthLogin.setLogInAt(headers.getOperatedAt());
        userAuthLogin.setIpAddress(headers.getClientIp());
        if (latitude != null && longitude != null) {
            userAuthLogin.setLatitude(latitude);
            userAuthLogin.setLongitude(longitude);
        }

        userAuthLoginRepository.save(userAuthLogin);

        // LOGIN HISTORY
        UserAuthLoginHistory userAuthLoginHistory = userAuthLoginHistoryRepository.findByAuthToken(hashedAccessToken);

        if (userAuthLoginHistory == null) {

            userAuthLoginHistory = new UserAuthLoginHistory();
            userAuthLoginHistory.setUserAuthDevice(userAuthDevice);
            userAuthLoginHistory.setActiveAt(headers.getOperatedAt());
            userAuthLoginHistory.setOperationStatus(1);
            userAuthLoginHistory.setVisibleStatus(1);
            userAuthLoginHistory.setEnableStatus(1);
            userAuthLoginHistory.setDeletedStatus(0);
        } else {
            userAuthLoginHistory.setUpdatedAt(headers.getOperatedAt());
            userAuthLoginHistory.setUpdatedBy(headers.getOperatedBy());
        }

        userAuthLoginHistory.setUserAuth(userAuth);
        userAuthLoginHistory.setAuthTokenType("Bearer");
        userAuthLoginHistory.setAuthToken(hashedAccessToken);
        userAuthLoginHistory.setAuthActiveAt(headers.getOperatedAt());
        userAuthLoginHistory.setLogInAt(headers.getOperatedAt());
        userAuthLoginHistory.setIpAddress(headers.getClientIp());
        if (latitude != null && longitude != null) {
            userAuthLoginHistory.setLatitude(latitude);
            userAuthLoginHistory.setLongitude(longitude);
        }

        userAuthLoginHistoryRepository.save(userAuthLoginHistory);

        // LAST LOGIN
        UserAuth usrAuth = userAuthRepository.findByUserAuthId(userAuth.getUserAuthId());
        usrAuth.setLastLoginAt(headers.getOperatedAt());
        userAuthRepository.save(usrAuth);

        Map<String, Object> userProfileMap = authDao.getLoginProfileByUserAuthId(headers, userAuth.getUserAuthId());

        Map<String, Object> authMap = new LinkedHashMap<>();
        authMap.put("tokenType", "Bearer");
        authMap.put("refreshToken", refreshToken);
        authMap.put("accessToken", accessToken);
        authMap.put("ttl", jwtUtil.getAccessTokenTtlMinutes());
        authMap.put("ttlType", "Minutes");
        authMap.put("auth", userProfileMap);

        return authMap;
    }

    /**
     * Returns the device of the current request, creating it when the device token is unknown.
     */
    private Device resolveDevice(Headers headers) {

        if (StringUtils.isBlank(headers.getDeviceToken())) {
            return null;
        }

        UUID deviceId = authDao.findDeviceIdByNotificationDeviceToken(headers, headers.getDeviceToken());

        if (deviceId != null) {
            return deviceRepository.findById(deviceId).orElse(null);
        }

        Device device = new Device();
        device.setDeviceTitle(headers.getDeviceName());
        device.setDeviceOsTitle(headers.getDeviceOS());
        device.setDeviceOsVersion(headers.getDeviceVersion());
        device.setDevicePlatform(headers.getDevicePlatform());
        device.setNotificationPlatform(headers.getNotificationPlatform());
        device.setNotificationDeviceToken(headers.getDeviceToken());
        device.setActiveAt(headers.getOperatedAt());
        device.setOperationStatus(1);
        device.setVisibleStatus(1);
        device.setEnableStatus(1);
        device.setDeletedStatus(0);

        return deviceRepository.save(device);
    }

    /**
     * Returns the user-auth-device of the current request. For a new session the previously
     * active session of the same device is removed first (the monolith behaviour).
     */
    private UserAuthDevice resolveUserAuthDevice(Headers headers, UserAuth userAuth, Device device, boolean isNewSession) {

        if (isNewSession) {

            // REMOVE THE CURRENT USER LOGIN ON THE CURRENT DEVICE
            List<UserAuthDevice> userAuthDevices = userAuthDeviceRepository.findByUserAuthIdAndDeviceId(
                    userAuth.getUserAuthId(),
                    device != null ? device.getDeviceId() : null
            );

            if (userAuthDevices != null && !userAuthDevices.isEmpty()) {

                List<UUID> userAuthDeviceIds = new ArrayList<>();
                for (UserAuthDevice userAuthDevice : userAuthDevices) {
                    if (userAuthDevice.getDevice() != null && userAuthDevice.getDevice().getNotificationDeviceToken() != null) {
                        userAuthDeviceIds.add(userAuthDevice.getUserAuthDeviceId());
                    }
                }

                if (!userAuthDeviceIds.isEmpty()) {
                    userAuthLoginRepository.permanentDeleteByUserAuthDeviceIds(userAuthDeviceIds);
                    userAuthLoginHistoryRepository.deleteByUserAuthDeviceIds(userAuthDeviceIds);
                }
            }
        }

        UserAuthDevice userAuthDevice = new UserAuthDevice();
        userAuthDevice.setUserAuth(userAuth);
        userAuthDevice.setDevice(device);
        userAuthDevice.setActiveAt(headers.getOperatedAt());
        userAuthDevice.setOperationStatus(1);
        userAuthDevice.setVisibleStatus(1);
        userAuthDevice.setEnableStatus(1);
        userAuthDevice.setDeletedStatus(0);

        return userAuthDeviceRepository.save(userAuthDevice);
    }

    @Override
    public Map<String, Object> getDeviceActiveList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {

        int pageNum = (int) filter.get("pageNum");
        int pageSize = (int) filter.get("pageSize");

        int total = pageSize > 0 ? authDao.recordCountDeviceActiveList(headers, filter, fields, sorting) : 0;
        List<Map<String, Object>> deviceActiveList = authDao.selectDeviceActiveList(headers, filter, fields, sorting);

        return Paginate.starPage(pageNum, pageSize, (total > 0 ? total : deviceActiveList.size()), deviceActiveList);
    }

    @Override
    @Transactional
    public void terminateDevice(Headers headers, List<UUID> userAuthDeviceIds) {

        if (userAuthDeviceIds == null || userAuthDeviceIds.isEmpty()) {
            return;
        }

        Integer userAuthDeviceDeleted = userAuthDeviceRepository.deleteByUserAuthDeviceIds(userAuthDeviceIds);

        if (userAuthDeviceDeleted != null && userAuthDeviceDeleted == 1) {
            // Collect the tokens of the sessions that are about to be removed, so their Redis
            // cache entries can be dropped as well. Otherwise the interceptor would keep
            // serving the terminated sessions from its cache.
            java.util.Set<String> revokedTokens = userAuthLoginDaoTokens(userAuthDeviceIds);

            userAuthLoginRepository.permanentDeleteByUserAuthDeviceIds(userAuthDeviceIds);
            userAuthLoginHistoryRepository.deleteByUserAuthDeviceIds(userAuthDeviceIds, headers.getOperatedBy().getUserAuthId());

            if (stringRedisTemplate != null) {
                try {
                    for (String token : revokedTokens) {
                        stringRedisTemplate.delete("session:active:" + token);
                    }
                } catch (Exception e) {
                    log.warn("Failed to drop device session cache in Redis: {}", e.getMessage());
                }
            }
        }
    }

    /**
     * Returns the stored auth tokens of the sessions bound to the given devices.
     */
    private java.util.Set<String> userAuthLoginDaoTokens(List<UUID> userAuthDeviceIds) {

        java.util.Set<String> tokens = new java.util.HashSet<>();

        if (userAuthDeviceIds == null || userAuthDeviceIds.isEmpty()) {
            return tokens;
        }

        String sql = "select auth_token from user_auth_login where user_auth_device_id in ("
                + userAuthDeviceIds.stream().map(id -> "?").collect(java.util.stream.Collectors.joining(", "))
                + ")";

        try {
            tokens.addAll(jdbcTemplate.queryForList(sql, String.class, userAuthDeviceIds.toArray()));
        } catch (Exception e) {
            log.warn("Could not collect the session tokens of the terminated devices: {}", e.getMessage());
        }

        return tokens;
    }

    @Override
    public void authenticated(Headers headers) {

        boolean errStatus = false;
        HttpStatusCode errCode = null;
        String errMessage = "";

        String username = headers.getOperatedBy() != null ? headers.getOperatedBy().getUsername() : null;

        UserAuth userAuth = username != null ? userAuthRepository.findByUsername(username) : null;

        if (userAuth != null) {

            // USER AUTH ACTIVE
            UserAuth userActive = userAuthRepository.findUserAuthActive(username);

            if (!errStatus && userActive == null) {
                errStatus = true;
                errCode = HttpStatus.UNAUTHORIZED;
                errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "ACCOUNT_IS_DISABLED");
            }

            // TOKEN VALID
            String authToken = headers.getAccessToken();
            UserAuthLogin userAuthLogin = userAuthLoginRepository.findByAuthToken(appUtil.generateHmacSHA256Hex(authToken));

            if (userAuthLogin == null) {
                errStatus = true;
                errCode = HttpStatus.UNAUTHORIZED;
                errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "UNAUTHORIZED");
            }

            // CHECK FORCE CHANGE PASSWORD
            if (!errStatus && userActive != null && userActive.getForceChangePassword() != null && userActive.getForceChangePassword() == 1) {
                errStatus = true;
                errCode = HttpStatus.UNAUTHORIZED;
                errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "REQUIRED_CHANGE_PASSWORD");
            }

            // CHECK PASSWORD EXPIRE
            if (!errStatus && userActive != null && userActive.getPasswordExpireAt() != null) {

                LocalDateTime now = LocalDateTime.now();
                LocalDateTime passwordExpireAt = userActive.getPasswordExpireAt();

                if (passwordExpireAt.isBefore(now)) {
                    errStatus = true;
                    errCode = HttpStatus.UNAUTHORIZED;
                    errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "PASSWORD_EXPIRED");
                }
            }
        } else {
            errStatus = true;
            errCode = HttpStatus.UNAUTHORIZED;
            errMessage = msgLocaleUtil.setMessage(headers.getRequest(), "UNAUTHORIZED");
        }

        if (errStatus) {
            throw new ResponseStatusException(errCode, errMessage);
        }
    }

    /**
     * Checks that the account is enabled, not deleted and not expired.
     */
    private void checkAccountStatus(Headers headers, UserAuth userAuth) {

        Integer enableStatus = userAuth.getEnableStatus();
        Integer deletedStatus = userAuth.getDeletedStatus();
        LocalDateTime activeAt = userAuth.getActiveAt();
        LocalDateTime expireAt = userAuth.getExpireAt();

        LocalDateTime now = LocalDateTime.now();

        boolean notActive = (enableStatus == null || enableStatus != 1)
                || (deletedStatus != null && deletedStatus != 0)
                || (activeAt != null && activeAt.isAfter(now))
                || (expireAt != null && expireAt.isBefore(now));

        if (notActive) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, msgLocaleUtil.setMessage(headers.getRequest(), "ACCOUNT_IS_DISABLED"));
        }
    }
}
