package com.backend.innfrapulseapi.util;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.configuration.LanguageConfig;
import com.backend.innfrapulseapi.feature.userAuth.model.UserAuth;
import com.backend.innfrapulseapi.feature.userAuth.repository.UserAuthRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;

@Component
public class HeaderUtil {

    private AppUtil appUtil;
    private JwtUtil jwtUtil;
    private UserAuthRepository userAuthRepository;
    private com.backend.innfrapulseapi.feature.userAuthLogin.repository.UserAuthLoginRepository userAuthLoginRepository;
    private org.springframework.data.redis.core.StringRedisTemplate stringRedisTemplate;

    @Autowired
    public void setAppUtil(AppUtil appUtil) {
        this.appUtil = appUtil;
    }

    @Autowired
    public void setJwtUtil(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Autowired
    public void setUserAuthRepository(UserAuthRepository userAuthRepository) {
        this.userAuthRepository = userAuthRepository;
    }

    @Autowired
    public void setUserAuthLoginRepository(com.backend.innfrapulseapi.feature.userAuthLogin.repository.UserAuthLoginRepository userAuthLoginRepository) {
        this.userAuthLoginRepository = userAuthLoginRepository;
    }

    @Autowired(required = false)
    public void setStringRedisTemplate(org.springframework.data.redis.core.StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    private String getClientIp(HttpServletRequest request) {
        if (request == null) return null;
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        return ip;
    }

    public Headers initHeader(HttpServletRequest request) {
        String accessToken = null;
        String language = "en";
        String timezone = "UTC";
        String deviceToken = null;
        String notificationPlatform = null;
        String devicePlatform = null;
        String deviceName = null;
        String deviceOS = null;
        String deviceVersion = null;
        String appVersion = null;
        Long buildNumber = null;
        Long requestTime = null;
        String clientIp = null;
        String signature = null;
        String clientRequestId = null;

        if (request != null) {
            String bearerToken = StringUtils.isNotBlank(request.getHeader("Authorization")) ? request.getHeader("Authorization") : "";
            accessToken = bearerToken.replace("Bearer ", "").trim();

            if (StringUtils.isNotBlank(request.getHeader("Accept-Language"))) {
                language = request.getHeader("Accept-Language").toLowerCase();
                if (language.equals("km")) {
                    language = "kh";
                } else if (language.equals("zh")) {
                    language = "cn";
                }
                Locale locale = Locale.forLanguageTag(language);
                if (!LanguageConfig.locales.contains(locale)) {
                    language = "en";
                }
            }

            timezone = StringUtils.isNotBlank(request.getHeader("Timezone")) ? request.getHeader("Timezone") : "UTC";
            deviceToken = request.getHeader("Device-Token");
            notificationPlatform = request.getHeader("Notification-Platform");
            devicePlatform = request.getHeader("Device-Platform");
            deviceName = request.getHeader("Device-Name");
            deviceOS = request.getHeader("Device-OS");
            deviceVersion = request.getHeader("Device-Version");
            appVersion = request.getHeader("App-Version");
            buildNumber = StringUtils.isNotBlank(request.getHeader("Build-Number")) && appUtil.isNumber(request.getHeader("Build-Number"))
                    ? Long.valueOf(request.getHeader("Build-Number")) : null;
            requestTime = StringUtils.isNotBlank(request.getHeader("Request-Time")) && appUtil.isNumber(request.getHeader("Request-Time"))
                    ? Long.valueOf(request.getHeader("Request-Time")) : null;
            clientIp = getClientIp(request);
            signature = request.getHeader("Signature");
            clientRequestId = request.getHeader("Client-Request-Id");
        }

        Headers headers = new Headers();
        headers.setRequest(request);
        headers.setAccessToken(accessToken);
        headers.setLanguage(language);
        headers.setTimezone(timezone);
        headers.setDeviceToken(deviceToken);
        headers.setNotificationPlatform(notificationPlatform);
        headers.setDevicePlatform(devicePlatform);
        headers.setDeviceName(deviceName);
        headers.setDeviceOS(deviceOS);
        headers.setDeviceVersion(deviceVersion);
        headers.setAppVersion(appVersion);
        headers.setBuildNumber(buildNumber);
        headers.setRequestTime(requestTime);
        headers.setClientIp(clientIp);
        headers.setSignature(signature);
        headers.setClientRequestId(clientRequestId);
        headers.setOperatedAt(LocalDateTime.now());

        if (StringUtils.isNotBlank(accessToken) && jwtUtil != null && userAuthRepository != null) {
            try {
                if (jwtUtil.validateToken(accessToken)) {
                    boolean sessionActive = true;
                    if (appUtil != null) {
                        String hashedToken = appUtil.generateHmacSHA256Hex(accessToken);
                        String sessionKey = "session:active:" + hashedToken;

                        boolean cacheHit = false;
                        if (stringRedisTemplate != null) {
                            try {
                                cacheHit = Boolean.TRUE.equals(stringRedisTemplate.hasKey(sessionKey));
                            } catch (Exception ignored) {
                                cacheHit = false;
                            }
                        }

                        if (cacheHit) {
                            sessionActive = true;
                        } else if (userAuthLoginRepository != null) {
                            com.backend.innfrapulseapi.feature.userAuthLogin.model.UserAuthLogin session = userAuthLoginRepository.findByAuthToken(hashedToken);
                            if (session == null || session.getRevokedAt() != null) {
                                sessionActive = false;
                            } else if (stringRedisTemplate != null) {
                                try {
                                    stringRedisTemplate.opsForValue().set(
                                            sessionKey,
                                            session.getUserAuth().getUserAuthId().toString(),
                                            java.time.Duration.ofHours(24)
                                    );
                                } catch (Exception ignored) {
                                }
                            }
                        }
                    }
                    if (sessionActive) {
                        UUID userAuthId = jwtUtil.extractUserAuthId(accessToken);
                        UserAuth userAuth = userAuthRepository.findByUserAuthId(userAuthId);
                        headers.setOperatedBy(userAuth);
                    }
                }
            } catch (Exception ignored) {
            }
        }

        return headers;
    }
}
