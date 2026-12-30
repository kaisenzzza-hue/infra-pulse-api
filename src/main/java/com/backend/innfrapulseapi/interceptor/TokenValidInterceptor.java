package com.backend.innfrapulseapi.interceptor;

import com.backend.innfrapulseapi.feature.userAuthLogin.model.UserAuthLogin;
import com.backend.innfrapulseapi.feature.userAuthLogin.repository.UserAuthLoginRepository;
import com.backend.innfrapulseapi.util.AppUtil;
import com.backend.innfrapulseapi.util.JwtUtil;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class TokenValidInterceptor implements HandlerInterceptor {

    private final MsgLocaleUtil msgLocaleUtil;
    private final UserAuthLoginRepository userAuthLoginRepository;
    private final AppUtil appUtil;
    private final JwtUtil jwtUtil;

    @Autowired(required = false)
    private org.springframework.data.redis.core.StringRedisTemplate stringRedisTemplate;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {

        // Allow CORS preflight requests
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.isBlank(bearerToken) || !bearerToken.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, msgLocaleUtil.setMessage(request, "UNAUTHORIZED"));
        }

        String token = bearerToken.substring("Bearer ".length()).trim();
        if (StringUtils.isBlank(token)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, msgLocaleUtil.setMessage(request, "UNAUTHORIZED"));
        }

        // 1. Check cryptographic JWT validity & expiration
        if (!jwtUtil.validateToken(token)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, msgLocaleUtil.setMessage(request, "UNAUTHORIZED"));
        }

        String hashedToken = appUtil.generateHmacSHA256Hex(token);
        String sessionKey = "session:active:" + hashedToken;

        // 2. High-performance Redis cache check (if Redis is available)
        if (stringRedisTemplate != null) {
            try {
                Boolean isActive = stringRedisTemplate.hasKey(sessionKey);
                if (Boolean.TRUE.equals(isActive)) {
                    try {
                        UUID userAuthId = jwtUtil.extractUserAuthId(token);
                        if (userAuthId != null) {
                            stringRedisTemplate.opsForValue().set("presence:" + userAuthId, "ONLINE", java.time.Duration.ofSeconds(60));
                        }
                    } catch (Exception ignored) {
                    }
                    return true;
                }
            } catch (Exception e) {
                log.debug("Redis cache check unavailable: {}", e.getMessage());
            }
        }

        // 3. Fallback to database if not in cache (e.g. after Redis restart or when Redis is disabled)
        UserAuthLogin userAuthLogin = userAuthLoginRepository.findByAuthToken(hashedToken);
        if (userAuthLogin == null || userAuthLogin.getRevokedAt() != null) {
            log.warn("Access token not found in active session store (may have been logged out or revoked): {}", request.getRequestURI());
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, msgLocaleUtil.setMessage(request, "UNAUTHORIZED"));
        }

        // Repopulate Redis cache for remaining session lifetime (if Redis is available)
        if (stringRedisTemplate != null) {
            try {
                stringRedisTemplate.opsForValue().set(
                        sessionKey,
                        userAuthLogin.getUserAuth().getUserAuthId().toString(),
                        java.time.Duration.ofHours(24)
                );
            } catch (Exception ignored) {
            }
        }

        return true;
    }
}
