package com.backend.innfrapulseapi.util;

import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Ported from monolith util/DBUtil.java.
 *
 * The monolith generated the numbers from the business configuration table
 * "config_seq_formatter" (prefix code, date formatters, sequence digits) and incremented the
 * counter with a separate UPDATE statement executed by the calling service. That configuration
 * table is not part of this port, so the counter now lives in Postgres:
 *  - a native sequence named "seq_<module_code>" provides the value through nextval(),
 *  - the "sequence_number" table records the last value handed out for a module code.
 */
@Component
@RequiredArgsConstructor
public class DBUtil {

    private final JdbcTemplate jdbcTemplate;
    private final AppUtil appUtil;

    public Boolean findRecordExistByString(String tableName, String fieldCondition, String conditionValue) {

        String sql = "select exists (select " + fieldCondition + " from " + tableName + " where " + fieldCondition + " = " + conditionValue + ") as is_record_exist";

        try {
            Boolean result = jdbcTemplate.queryForObject(sql, Boolean.class);
            return Boolean.TRUE.equals(result);
        } catch (Exception e) {
            return false;
        }
    }

    public String generateSequence(String moduleCode) {

        if (StringUtils.isBlank(moduleCode)) {
            return null;
        }

        Long nextValue = nextValueFromSequenceNumberTable(moduleCode);

        if (nextValue == null) {
            nextValue = nextValueFromPostgresSequence(moduleCode);
        }

        if (nextValue == null) {
            // TODO: the "sequence_number" table and the per module Postgres sequences
            //  (seq_<module_code>) have to be created by the Flyway migration owner.
            //  Until they exist a generated string is returned instead of a real sequence.
            return moduleCode + "-" + java.util.UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        }

        return moduleCode + String.format("%06d", nextValue);
    }

    private Long nextValueFromSequenceNumberTable(String moduleCode) {

        String sql = "insert into sequence_number (module_code, current_value) values (?, 1) " +
                "on conflict (module_code) do update set current_value = sequence_number.current_value + 1 " +
                "returning current_value";

        try {
            Map<String, Object> row = jdbcTemplate.queryForObject(sql, (rs, rowNum) -> {

                Map<String, Object> objMap = new LinkedHashMap<>();
                objMap.put("moduleCode", appUtil.hasColumn(rs, "module_code"));
                objMap.put("currentValue", appUtil.hasColumn(rs, "current_value"));

                return objMap;
            }, moduleCode);

            if (row == null || row.get("currentValue") == null) {
                return null;
            }

            return ((Number) row.get("currentValue")).longValue();
        } catch (Exception e) {
            return null;
        }
    }

    private Long nextValueFromPostgresSequence(String moduleCode) {

        String sequenceName = "seq_" + moduleCode.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_");

        try {
            return jdbcTemplate.queryForObject("select nextval(cast(? as regclass))", Long.class, sequenceName);
        } catch (Exception e) {
            return null;
        }
    }
}
