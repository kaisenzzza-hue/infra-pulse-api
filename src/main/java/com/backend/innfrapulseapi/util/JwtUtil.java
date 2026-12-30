package com.backend.innfrapulseapi.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtUtil {

    @Value("${jwt.secret:chotmai_chat_system_super_secure_secret_key_minimum_256_bits_length_123456}")
    private String jwtSecret;

    @Value("${jwt.access-token-expiration-minutes:1440}") // 24 hours
    private long accessTokenExpirationMinutes;

    @Value("${jwt.refresh-token-expiration-days:30}") // 30 days
    private long refreshTokenExpirationDays;

    private SecretKey getSigningKey() {
        String effectiveSecret = org.apache.commons.lang3.StringUtils.isNotBlank(jwtSecret)
                ? jwtSecret
                : "chotmai_chat_system_super_secure_secret_key_minimum_256_bits_length_123456";
        byte[] keyBytes = effectiveSecret.getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateAccessToken(UUID userAuthId, String accountNumber, String username) {
        long expirationMs = accessTokenExpirationMinutes * 60 * 1000;
        return Jwts.builder()
                .subject(userAuthId.toString())
                .claim("accountNumber", accountNumber)
                .claim("username", username)
                .claim("tokenType", "access")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expirationMs))
                .signWith(getSigningKey())
                .compact();
    }

    public String generateRefreshToken(UUID userAuthId, String accountNumber) {
        long expirationMs = refreshTokenExpirationDays * 24 * 60 * 60 * 1000;
        return Jwts.builder()
                .subject(userAuthId.toString())
                .claim("accountNumber", accountNumber)
                .claim("tokenType", "refresh")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expirationMs))
                .signWith(getSigningKey())
                .compact();
    }

    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean validateToken(String token) {
        try {
            parseToken(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public UUID extractUserAuthId(String token) {
        Claims claims = parseToken(token);
        return UUID.fromString(claims.getSubject());
    }

    public String extractAccountNumber(String token) {
        Claims claims = parseToken(token);
        return claims.get("accountNumber", String.class);
    }

    public long getAccessTokenTtlMinutes() {
        return accessTokenExpirationMinutes;
    }
}
