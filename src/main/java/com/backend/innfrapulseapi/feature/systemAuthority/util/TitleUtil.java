package com.backend.innfrapulseapi.feature.systemAuthority.util;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.feature.systemAuthority.model.SaveTitleDto;
import com.backend.innfrapulseapi.feature.systemAuthority.model.TitleDto;
import com.backend.innfrapulseapi.util.AppUtil;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
import org.apache.commons.lang3.StringUtils;
import org.apache.ibatis.jdbc.SQL;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Ported from monolith util/TitleUtil.java.
 *
 * The monolith kept this helper in the shared util package. The identity-service does not own
 * that package, so the helper is hosted by the systemAuthority feature package and shared by
 * every feature exposing the translation title endpoints (company system role, company system
 * authority, company system authority platform and company mobile role).
 *
 * Adaptations:
 *  - org.apache.logging.log4j.util.Strings -> org.apache.commons.lang3.StringUtils
 *  - AppUtil.snakeCaseToCamelCase() does not exist in the identity-service AppUtil, the
 *    conversion is inlined below.
 */
@Component
public class TitleUtil {

    private final JdbcTemplate jdbcTemplate;
    private final AppUtil appUtil;
    private final MsgLocaleUtil msgLocaleUtil;

    public TitleUtil(JdbcTemplate jdbcTemplate, AppUtil appUtil, MsgLocaleUtil msgLocaleUtil) {
        this.jdbcTemplate = jdbcTemplate;
        this.appUtil = appUtil;
        this.msgLocaleUtil = msgLocaleUtil;
    }

    public List<Map<String, Object>> getList(Headers headers, String tableName, String parentFieldName, UUID parentId, String fieldName) {

        String sql = new SQL() {{
            SELECT("lg." + fieldName);
            SELECT("lc.language_code");
            SELECT("lc.language_title");
            SELECT("lc.flag_icon_url");

            FROM("language as lc");
            LEFT_OUTER_JOIN(tableName + " as lg on lg.lang = lc.language_code and lg." + parentFieldName + "" + appUtil.uuidToStringWithQuote(parentId) + " and lg.enable_status = 1 and lg.deleted_status = 0");

            ORDER_BY("lc.order_level");
        }}.toString();

        RowMapper<Map<String, Object>> mapper = (rs, rowNum) -> {

            Map<String, Object> objectMap = new LinkedHashMap<>();

            objectMap.put("lang", appUtil.hasColumn(rs, "language_code"));
            objectMap.put("title", appUtil.hasColumn(rs, fieldName));
            objectMap.put("flagIconUrl", appUtil.hasColumn(rs, "flag_icon_url"));
            objectMap.put("description", appUtil.hasColumn(rs, "language_title"));

            return objectMap;
        };

        return jdbcTemplate.query(sql, mapper);
    }

    @Transactional
    public void save(Headers headers, String tableName, String parentFieldName, String fieldName, SaveTitleDto saveLanguageTitleDto) {

        List<String> acceptLanguages = List.of("en", "kh", "cn");

        for (TitleDto language : saveLanguageTitleDto.languages()) {

            String languageTitle = StringUtils.isNotBlank(language.title()) ? ("'" + language.title() + "'") : null;

            String lang = StringUtils.isNotBlank(language.lang()) ? language.lang().trim().toLowerCase() : null;

            lang = Objects.equals(lang, "km") ? "kh" : lang;
            lang = Objects.equals(lang, "zh") ? "cn" : lang;

            if (StringUtils.isBlank(lang)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, msgLocaleUtil.setMessage(headers.getRequest(), "LANGUAGE_CODE_CANNOT_BE_NULL"));
            }

            if (!acceptLanguages.contains(lang)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, msgLocaleUtil.setMessage(headers.getRequest(), "INVALID_LANGUAGE_CODE") + " :(" + language.lang() + ").");
            }

            String finalLang = lang;
            String sql = new SQL() {{
                SELECT(fieldName);
                SELECT("lang");
                FROM(tableName);
                WHERE(parentFieldName + "" + appUtil.uuidToStringWithQuote(saveLanguageTitleDto.parentId()));

                AND();
                WHERE("lang = '" + finalLang + "'");

                AND();
                WHERE("enable_status = 1", "deleted_status = 0");

                LIMIT(1);
            }}.toString();

            RowMapper<Map<String, Object>> langTableMapper = (rs, rowNum) -> {

                Map<String, Object> objectMap = new LinkedHashMap<>();

                objectMap.put(snakeCaseToCamelCase(fieldName), appUtil.hasColumn(rs, fieldName));
                objectMap.put("lang", finalLang);
                return objectMap;
            };

            Map<String, Object> langTableRecord;

            try {
                langTableRecord = jdbcTemplate.queryForObject(sql, langTableMapper);
            } catch (Exception e) {
                langTableRecord = null;
            }

            SQL sqlSave = new SQL();

            if (langTableRecord != null) {

                sqlSave.UPDATE(tableName + " set " + fieldName + " = " + languageTitle + ", updated_by = '" + headers.getOperatedBy().getUserAuthId() + "', updated_at = '" + headers.getOperatedAt() + "' where " + parentFieldName + "" + appUtil.uuidToStringWithQuote(saveLanguageTitleDto.parentId()) + " and lang  = '" + lang + "'");

            } else {

                if (StringUtils.isNotBlank(languageTitle)) {
                    sqlSave.INSERT_INTO(tableName + "(" + parentFieldName + ", " + fieldName + ", lang ) values(" + appUtil.uuidToString(saveLanguageTitleDto.parentId()) + ", " + languageTitle + ", '" + lang + "')");
                }

            }

            jdbcTemplate.update(sqlSave.toString());
        }
    }

    /**
     * Inlined from the monolith AppUtil.snakeCaseToCamelCase().
     */
    private String snakeCaseToCamelCase(String snakeCase) {

        if (StringUtils.isBlank(snakeCase)) {
            return snakeCase;
        }

        StringBuilder camelCase = new StringBuilder();

        String[] words = snakeCase.split("_");

        camelCase.append(words[0].toLowerCase());

        for (int i = 1; i < words.length; i++) {
            camelCase.append(words[i].substring(0, 1).toUpperCase());
            camelCase.append(words[i].substring(1));
        }

        return camelCase.toString();
    }
}
