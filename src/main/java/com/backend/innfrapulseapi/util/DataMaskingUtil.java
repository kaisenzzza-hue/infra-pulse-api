package com.backend.innfrapulseapi.util;

import org.apache.commons.lang3.StringUtils;

/**
 * Production utility for PII and sensitive data masking in logs,
 * audit trails, and client payloads (Phase 7 Security & Compliance).
 */
public final class DataMaskingUtil {

    private DataMaskingUtil() {}

    /**
     * Masks phone number showing only the first few and last 2 digits.
     * e.g. "012345678" -> "012****78", "+85512345678" -> "+8551****78"
     */
    public static String maskPhone(String phone) {
        if (StringUtils.isBlank(phone)) return "";
        String clean = phone.trim();
        if (clean.length() <= 4) return "****";
        int prefixLen = clean.startsWith("+") ? Math.min(5, clean.length() - 2) : Math.min(3, clean.length() - 2);
        int suffixLen = 2;
        String prefix = clean.substring(0, prefixLen);
        String suffix = clean.substring(clean.length() - suffixLen);
        int maskLen = Math.max(2, clean.length() - prefixLen - suffixLen);
        return prefix + "*".repeat(maskLen) + suffix;
    }

    /**
     * Masks email keeping the first character, domain name, and TLD.
     * e.g. "john.doe@example.com" -> "j***e@example.com"
     */
    public static String maskEmail(String email) {
        if (StringUtils.isBlank(email)) return "";
        int atIndex = email.indexOf('@');
        if (atIndex <= 1) return "***" + (atIndex >= 0 ? email.substring(atIndex) : "");
        String username = email.substring(0, atIndex);
        String domain = email.substring(atIndex);
        String maskedUser = username.charAt(0) + "***" + username.charAt(username.length() - 1);
        return maskedUser + domain;
    }

    /**
     * Masks secrets, bearer tokens, or API keys.
     * e.g. "sec_ab12cd34ef56" -> "sec_***ef56"
     */
    public static String maskSecret(String secret) {
        if (StringUtils.isBlank(secret)) return "";
        if (secret.length() <= 6) return "******";
        String prefix = secret.substring(0, 4);
        String suffix = secret.substring(secret.length() - 4);
        return prefix + "****" + suffix;
    }
}
