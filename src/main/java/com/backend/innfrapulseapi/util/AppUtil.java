package com.backend.innfrapulseapi.util;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.sql.JDBCType;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Component
public class AppUtil {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final String HMAC_SHA512 = "HmacSHA512";
    private final String HMAC_SHA256 = "HmacSHA256";

    @Value("${project.key:ebb024af-bbd3-4739-87bb-1d24dd5bca4c}")
    private String projectKey = "ebb024af-bbd3-4739-87bb-1d24dd5bca4c";

    @Value("${project.aes-key:tg0m1k1hgYJmKkq2WiQNMoE0zjLjdvDuspGqnDoFRhk=}")
    private String projectAESKey = "tg0m1k1hgYJmKkq2WiQNMoE0zjLjdvDuspGqnDoFRhk=";

    public String getProjectKey() {
        return StringUtils.isNotBlank(projectKey) ? projectKey : "ebb024af-bbd3-4739-87bb-1d24dd5bca4c";
    }

    public String getProjectAESKey() {
        return StringUtils.isNotBlank(projectAESKey) ? projectAESKey : "tg0m1k1hgYJmKkq2WiQNMoE0zjLjdvDuspGqnDoFRhk=";
    }

    public String aesEncrypt(String data) {
        try {
            String effectiveKey = getProjectAESKey();
            byte[] decodedKey = Base64.getDecoder().decode(effectiveKey);
            SecretKeySpec secretKey = new SecretKeySpec(decodedKey, "AES");
            Cipher cipher = Cipher.getInstance("AES");
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);
            byte[] encryptedBytes = cipher.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(encryptedBytes);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Encryption error: " + e.getMessage());
        }
    }

    public String aesDecrypt(String encryptedData) {
        try {
            String effectiveKey = getProjectAESKey();
            byte[] decodedKey = Base64.getDecoder().decode(effectiveKey);
            SecretKeySpec secretKey = new SecretKeySpec(decodedKey, "AES");
            Cipher cipher = Cipher.getInstance("AES");
            cipher.init(Cipher.DECRYPT_MODE, secretKey);
            byte[] decryptedBytes = cipher.doFinal(Base64.getDecoder().decode(encryptedData));
            return new String(decryptedBytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Decode Error: Invalid encrypted payload");
        }
    }

    public String generateHmacSHA512Base64(String value) {
        Mac hmacSha512;
        String result = null;
        try {
            final byte[] byteKey = projectKey.getBytes(StandardCharsets.UTF_8);
            hmacSha512 = Mac.getInstance(HMAC_SHA512);
            SecretKeySpec keySpec = new SecretKeySpec(byteKey, HMAC_SHA512);
            hmacSha512.init(keySpec);
            byte[] macData = hmacSha512.doFinal(value.getBytes(StandardCharsets.UTF_8));
            result = Base64.getEncoder().encodeToString(macData);
        } catch (InvalidKeyException | NoSuchAlgorithmException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "HMAC-SHA512 error: " + e.getMessage());
        }
        return result;
    }

    public String generateHmacSHA256Base64(String value) {
        Mac hmacSha256;
        String result = null;
        try {
            final byte[] byteKey = projectKey.getBytes(StandardCharsets.UTF_8);
            hmacSha256 = Mac.getInstance(HMAC_SHA256);
            SecretKeySpec keySpec = new SecretKeySpec(byteKey, HMAC_SHA256);
            hmacSha256.init(keySpec);
            byte[] macData = hmacSha256.doFinal(value.getBytes(StandardCharsets.UTF_8));
            result = Base64.getEncoder().encodeToString(macData);
        } catch (InvalidKeyException | NoSuchAlgorithmException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "HMAC-SHA256 error: " + e.getMessage());
        }
        return result;
    }

    public String generateHmacSHA512Hex(String value) {
        Mac hmacSha512;
        String result = null;
        try {
            final byte[] byteKey = projectKey.getBytes(StandardCharsets.UTF_8);
            hmacSha512 = Mac.getInstance(HMAC_SHA512);
            SecretKeySpec keySpec = new SecretKeySpec(byteKey, HMAC_SHA512);
            hmacSha512.init(keySpec);
            byte[] macData = hmacSha512.doFinal(value.getBytes(StandardCharsets.UTF_8));
            result = bytesToHex(macData);
        } catch (InvalidKeyException | NoSuchAlgorithmException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "HMAC-SHA512 error: " + e.getMessage());
        }
        return result;
    }

    public String generateHmacSHA256Hex(String value) {
        Mac hmacSha256;
        String result = null;
        try {
            final byte[] byteKey = projectKey.getBytes(StandardCharsets.UTF_8);
            hmacSha256 = Mac.getInstance(HMAC_SHA256);
            SecretKeySpec keySpec = new SecretKeySpec(byteKey, HMAC_SHA256);
            hmacSha256.init(keySpec);
            byte[] macData = hmacSha256.doFinal(value.getBytes(StandardCharsets.UTF_8));
            result = bytesToHex(macData);
        } catch (InvalidKeyException | NoSuchAlgorithmException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "HMAC-SHA256 error: " + e.getMessage());
        }
        return result;
    }

    public boolean verifyHmacSHA512Base64(String value, String receivedHmacSHA512) {
        String hmacSha512 = generateHmacSHA512Base64(value);
        return Objects.equals(hmacSha512, receivedHmacSHA512);
    }

    public boolean verifyHmacSHA256Base64(String value, String receivedHmacSHA256) {
        String hmacSha256 = generateHmacSHA256Base64(value);
        return Objects.equals(hmacSha256, receivedHmacSHA256);
    }

    public boolean verifyHmacSHA512Hex(String value, String receivedHmacSHA512) {
        String hmacSha512 = generateHmacSHA512Hex(value);
        return Objects.equals(hmacSha512, receivedHmacSHA512);
    }

    public boolean verifyHmacSHA256Hex(String value, String receivedHmacSHA256) {
        String hmacSha256 = generateHmacSHA256Hex(value);
        return Objects.equals(hmacSha256, receivedHmacSHA256);
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder hexString = new StringBuilder();
        for (byte b : bytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) {
                hexString.append('0');
            }
            hexString.append(hex);
        }
        return hexString.toString();
    }

    public Object hasColumn(ResultSet rs, String columnName) throws SQLException {
        ResultSetMetaData rsmd = rs.getMetaData();
        int columns = rsmd.getColumnCount();

        for (int x = 1; x <= columns; x++) {
            String columnLabel = rsmd.getColumnLabel(x);
            String actualColumnName = rsmd.getColumnName(x);

            if (columnName.equalsIgnoreCase(columnLabel) || columnName.equalsIgnoreCase(actualColumnName)) {
                int columnType = rsmd.getColumnType(x);
                JDBCType jdbcType = JDBCType.valueOf(columnType);
                String resultColumn = StringUtils.isNotBlank(columnLabel) ? columnLabel : actualColumnName;

                switch (jdbcType.toString()) {
                    case "TIMESTAMP":
                        return rs.getString(resultColumn);
                    default:
                        return rs.getObject(resultColumn);
                }
            }
        }
        return null;
    }

    public UUID uuidFromString(String uuid) {
        return StringUtils.isNotBlank(uuid) ? UUID.fromString(uuid) : null;
    }

    public String uuidToStringWithQuote(UUID uuid) {
        return uuid != null ? " = '" + uuid + "'" : " is null ";
    }

    public String uuidToString(UUID uuid) {
        return uuid != null ? "'" + uuid + "'" : null;
    }

    public boolean isNumber(String strNum) {
        if (strNum == null) return false;
        try {
            Double.parseDouble(strNum);
            return true;
        } catch (NumberFormatException nfe) {
            return false;
        }
    }

    public boolean allCharactersSame(String str) {
        if (str == null || str.isEmpty()) return true;
        int n = str.length();
        for (int i = 1; i < n; i++) {
            if (str.charAt(i) != str.charAt(0)) return false;
        }
        return true;
    }

    public boolean isUUID(String uuid) {
        return uuid != null && uuid.matches("[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}");
    }

    public List<UUID> excludeUUIDBlank(List<UUID> list) {
        List<UUID> result = new ArrayList<>();
        if (list != null) {
            for (UUID u : list) {
                if (u != null) {
                    result.add(u);
                }
            }
        }
        return result;
    }

    public <T> List<T> removeArrayDuplicate(List<T> list) {
        List<T> newList = new ArrayList<>();
        if (list == null) return newList;
        for (T element : list) {
            if (!newList.contains(element)) {
                newList.add(element);
            }
        }
        return newList;
    }

    public <T> List<T> removeArrayElement(List<T> input, Object deleteElement) {
        List<T> result = new ArrayList<>();
        if (input == null) return result;
        for (T item : input) {
            if (!Objects.equals(deleteElement, item)) {
                result.add(item);
            }
        }
        return result;
    }

    public LocalDateTime localDateTimeToUTC(String timezone, LocalDateTime dateTime) {
        if (dateTime != null) {
            String tz = StringUtils.isNotBlank(timezone) ? timezone : "UTC";
            ZonedDateTime zonedNZ = ZonedDateTime.of(dateTime, ZoneId.of(tz));
            LocalDateTime localUTC = zonedNZ.withZoneSameInstant(ZoneId.of("UTC")).toLocalDateTime();
            return LocalDateTime.parse(localUTC.format(FORMATTER), FORMATTER);
        }
        return null;
    }

    public LocalDateTime utcToLocalDateTime(String timezone, LocalDateTime dateTime) {
        if (dateTime != null) {
            String tz = StringUtils.isNotBlank(timezone) ? timezone : "UTC";
            ZonedDateTime zonedUTC = ZonedDateTime.of(dateTime, ZoneId.of("UTC"));
            LocalDateTime localNZ = zonedUTC.withZoneSameInstant(ZoneId.of(tz)).toLocalDateTime();
            return LocalDateTime.parse(localNZ.format(FORMATTER), FORMATTER);
        }
        return null;
    }

    public String utcToLocalDateTime(String timezone, Object dateTime) {
        if (dateTime == null) return null;
        String tz = StringUtils.isNotBlank(timezone) ? timezone : "UTC";
        if (dateTime instanceof LocalDateTime ldt) {
            return utcToLocalDateTime(tz, ldt) != null ? utcToLocalDateTime(tz, ldt).format(FORMATTER) : null;
        }
        String strDateTime = dateTime.toString();
        try {
            LocalDateTime ldt = LocalDateTime.parse(strDateTime.replace(" ", "T"));
            LocalDateTime converted = utcToLocalDateTime(tz, ldt);
            return converted != null ? converted.format(FORMATTER) : null;
        } catch (Exception e) {
            return strDateTime;
        }
    }
}
