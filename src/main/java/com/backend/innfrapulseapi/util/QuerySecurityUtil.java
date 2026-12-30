package com.backend.innfrapulseapi.util;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

public final class QuerySecurityUtil {

    private static final String AES_ALGORITHM = "AES/GCM/NoPadding";
    private static final String HMAC_ALGORITHM = "HmacSHA512";

    private static final int AES_KEY_LENGTH = 32; // 256-bit
    private static final int IV_LENGTH = 12;      // 96-bit
    private static final int TAG_LENGTH = 128;    // bits

    private static final String SEPARATOR = "\n";

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private QuerySecurityUtil() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * Encrypt JSON using AES-256-GCM.
     * Request-Time is used as AAD.
     * Result: Base64URL(IV + CipherText + AuthenticationTag)
     */
    public static String encrypt(String secret, Long requestTime, String jsonPayload) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException("Secret is required");
        }
        if (requestTime == null) {
            throw new IllegalArgumentException("Request-Time is required");
        }
        if (jsonPayload == null) {
            throw new IllegalArgumentException("JSON payload is required");
        }

        try {
            byte[] key = deriveKey(secret);
            byte[] iv = new byte[IV_LENGTH];
            SECURE_RANDOM.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(AES_ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(TAG_LENGTH, iv));
            cipher.updateAAD(String.valueOf(requestTime).getBytes(StandardCharsets.UTF_8));

            byte[] cipherText = cipher.doFinal(jsonPayload.getBytes(StandardCharsets.UTF_8));
            byte[] combined = new byte[iv.length + cipherText.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(cipherText, 0, combined, iv.length, cipherText.length);

            return Base64.getUrlEncoder().withoutPadding().encodeToString(combined);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to encrypt query data", e);
        }
    }

    /**
     * Decrypt query data supporting AES-256-GCM, legacy standard AES, and raw JSON.
     * Request-Time is used as AAD for GCM.
     */
    public static String decrypt(String secret, Long requestTime, String encryptedData) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException("Secret is required");
        }
        if (requestTime == null) {
            requestTime = 0L;
        }
        if (encryptedData == null || encryptedData.isBlank()) {
            throw new IllegalArgumentException("Encrypted data is required");
        }

        String trimmed = encryptedData.trim();

        // 1. If payload is already raw JSON, accept directly
        if ((trimmed.startsWith("{") && trimmed.endsWith("}")) || (trimmed.startsWith("[") && trimmed.endsWith("]"))) {
            return trimmed;
        }

        // 2. Try AES-256-GCM
        try {
            return decryptAesGcm(secret, requestTime, trimmed);
        } catch (Exception eGcm) {
            if (trimmed.contains(" ")) {
                try {
                    return decryptAesGcm(secret, requestTime, trimmed.replace(' ', '+'));
                } catch (Exception ignored) {
                }
            }

            // 3. Fallback to standard AES
            try {
                return decryptStandardAes(secret, trimmed);
            } catch (Exception eStd) {
                if (trimmed.contains(" ")) {
                    try {
                        return decryptStandardAes(secret, trimmed.replace(' ', '+'));
                    } catch (Exception ignored) {
                    }
                }
                throw new IllegalArgumentException("Invalid or tampered query data", eGcm);
            }
        }
    }

    private static String decryptAesGcm(String secret, Long requestTime, String encryptedData) throws Exception {
        byte[] combined;
        try {
            combined = Base64.getUrlDecoder().decode(encryptedData);
        } catch (IllegalArgumentException e) {
            combined = Base64.getDecoder().decode(encryptedData);
        }

        if (combined.length <= IV_LENGTH) {
            throw new IllegalArgumentException("Invalid encrypted data length");
        }

        byte[] iv = new byte[IV_LENGTH];
        System.arraycopy(combined, 0, iv, 0, IV_LENGTH);

        byte[] cipherText = new byte[combined.length - IV_LENGTH];
        System.arraycopy(combined, IV_LENGTH, cipherText, 0, cipherText.length);

        Exception lastException = null;
        for (byte[] key : resolveKeys(secret)) {
            try {
                Cipher cipher = Cipher.getInstance(AES_ALGORITHM);
                cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(TAG_LENGTH, iv));
                cipher.updateAAD(String.valueOf(requestTime).getBytes(StandardCharsets.UTF_8));
                byte[] plainText = cipher.doFinal(cipherText);
                return new String(plainText, StandardCharsets.UTF_8);
            } catch (Exception ex) {
                lastException = ex;
            }
        }

        throw (lastException != null ? lastException : new IllegalArgumentException("Decryption failed"));
    }

    private static String decryptStandardAes(String secret, String encryptedData) throws Exception {
        byte[] cipherBytes;
        try {
            cipherBytes = Base64.getDecoder().decode(encryptedData);
        } catch (IllegalArgumentException e) {
            cipherBytes = Base64.getUrlDecoder().decode(encryptedData);
        }

        Exception lastException = null;
        for (byte[] key : resolveKeys(secret)) {
            try {
                Cipher cipher = Cipher.getInstance("AES");
                cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"));
                byte[] decryptedBytes = cipher.doFinal(cipherBytes);
                return new String(decryptedBytes, StandardCharsets.UTF_8);
            } catch (Exception ex) {
                lastException = ex;
            }
        }

        throw (lastException != null ? lastException : new IllegalArgumentException("Standard AES decryption failed"));
    }

    private static List<byte[]> resolveKeys(String secret) throws Exception {
        List<byte[]> keys = new ArrayList<>();
        try {
            byte[] decoded = Base64.getDecoder().decode(secret);
            if (decoded.length == 16 || decoded.length == 24 || decoded.length == 32) {
                keys.add(decoded);
            }
        } catch (Exception ignored) {
        }
        keys.add(deriveKey(secret));
        return keys;
    }

    /**
     * Generate HMAC-SHA512 signature.
     */
    public static String generateSignature(Long requestTime, String clientRequestId, String data, String secret) {
        validateSignatureFields(requestTime, clientRequestId, data, secret);
        String canonicalString = buildCanonicalString(requestTime, clientRequestId, data);
        return hmacSha512(canonicalString, secret);
    }

    /**
     * Verify HMAC-SHA512 signature.
     */
    public static boolean verifySignature(Long requestTime, String clientRequestId, String data, String receivedSignature, String secret) {
        if (receivedSignature == null || receivedSignature.isBlank()) {
            return false;
        }

        try {
            String expectedSignature = generateSignature(requestTime, clientRequestId, data, secret);
            if (MessageDigest.isEqual(expectedSignature.getBytes(StandardCharsets.UTF_8), receivedSignature.getBytes(StandardCharsets.UTF_8))) {
                return true;
            }

            if (data != null && data.contains(" ")) {
                String expectedSignatureWithPlus = generateSignature(requestTime, clientRequestId, data.replace(' ', '+'), secret);
                return MessageDigest.isEqual(expectedSignatureWithPlus.getBytes(StandardCharsets.UTF_8), receivedSignature.getBytes(StandardCharsets.UTF_8));
            }

            return false;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Verify signature (if provided) and decrypt data.
     */
    public static String verifyAndDecrypt(Long requestTime, String clientRequestId, String data, String signature, String secret) {
        if (signature != null && !signature.isBlank()) {
            boolean valid = verifySignature(requestTime, clientRequestId, data, signature, secret);
            if (!valid) {
                throw new SecurityException("Invalid request signature");
            }
        }
        return decrypt(secret, requestTime, data);
    }

    private static String buildCanonicalString(Long requestTime, String clientRequestId, String data) {
        return String.valueOf(requestTime) + SEPARATOR + clientRequestId + SEPARATOR + data;
    }

    private static String hmacSha512(String data, String secret) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            SecretKeySpec key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM);
            mac.init(key);
            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate HMAC-SHA512 signature", e);
        }
    }

    private static byte[] deriveKey(String secret) throws Exception {
        return MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.UTF_8));
    }

    private static void validateSignatureFields(Long requestTime, String clientRequestId, String data, String secret) {
        if (requestTime == null) {
            throw new IllegalArgumentException("Request-Time is required");
        }
        if (clientRequestId == null || clientRequestId.isBlank()) {
            throw new IllegalArgumentException("Client-Request-Id is required");
        }
        if (data == null || data.isBlank()) {
            throw new IllegalArgumentException("Data is required");
        }
        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException("Secret is required");
        }
    }
}
