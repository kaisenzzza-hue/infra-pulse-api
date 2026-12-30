package com.backend.innfrapulseapi.util;

import com.backend.innfrapulseapi.base.Headers;
import org.apache.commons.lang3.StringUtils;
import org.apache.ibatis.jdbc.SQL;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Component
public class SqlUtil {

    private AppUtil appUtil;
    private MsgLocaleUtil msgLocaleUtil;
    private JdbcTemplate jdbcTemplate;

    @Autowired
    public void setAppUtil(AppUtil appUtil) {
        this.appUtil = appUtil;
    }

    @Autowired
    public void setMsgLocaleUtil(MsgLocaleUtil msgLocaleUtil) {
        this.msgLocaleUtil = msgLocaleUtil;
    }

    @Autowired
    public void setJdbcTemplate(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<String> aliasTableGenerate(List<String> fields) {
        List<String> at = new ArrayList<>();
        if (fields == null) return at;

        for (String field : fields) {
            String[] fs = field.split(",");
            for (String f : fs) {
                f = f.toLowerCase()
                        .replace("concat", "")
                        .replace("coalesce", "")
                        .replace("case", "")
                        .replace("when", "")
                        .replace("(", "")
                        .replace(")", "");

                String[] a = f.trim().split("\\.");
                if (a.length > 0 && StringUtils.isNotBlank(a[0])) {
                    String tableAlias = a[0].trim();
                    if (!at.contains(tableAlias)) {
                        at.add(tableAlias);
                    }
                }
            }
        }
        return at;
    }

    public SQL orderBy(SQL sql, List<Map<String, String>> sorting, String defaultSortingField) {
        if (sorting != null && !sorting.isEmpty()) {
            for (Map<String, String> sort : sorting) {
                List<String> sortingMethod = Arrays.asList("asc", "desc");
                String direction = sort.get("status");
                String dir = (direction != null && sortingMethod.contains(direction.toLowerCase())) ? direction.toLowerCase() : "asc";
                sql.ORDER_BY(sort.get("field") + " " + dir);
            }
        } else if (StringUtils.isNotBlank(defaultSortingField)) {
            sql.ORDER_BY(defaultSortingField);
        }
        return sql;
    }

    public SQL groupBy(SQL sql) {
        String sqlFieldsSelected = sql.toString();
        // Return sql unchanged if simple query; or apply custom group by logic when aggregates are present
        return sql;
    }

    public Integer recordCountAble(String sql) {
        String sqlStatement = new SQL() {{
            SELECT("count(*) as total_record");
            FROM("(" + sql + ") as count_able");
        }}.toString();

        RowMapper<Integer> rowMapper = (rs, rowNum) -> rs.getInt("total_record");
        Integer result = jdbcTemplate.queryForObject(sqlStatement, rowMapper);
        return result != null ? result : 0;
    }

    public String setQueryCondition(Headers headers, String strSearch) {
        String queryResult = null;
        if (strSearch == null) return " is not null ";
        strSearch = strSearch.trim().toLowerCase();

        if (strSearch.contains("*")) {
            if (!appUtil.allCharactersSame(strSearch)) {
                strSearch = strSearch.replace("*", "%");
                queryResult = " like '" + strSearch + "' ";
            }
        } else if (strSearch.contains(",")) {
            String[] array = strSearch.split(",");
            StringBuilder str = new StringBuilder("(");
            for (String arr : array) {
                str.append("'").append(arr.trim()).append("',");
            }
            str = new StringBuilder(str.substring(0, str.length() - 1));
            str.append(")");
            queryResult = " in " + str + " ";
        } else {
            queryResult = " = '" + strSearch + "' ";
        }

        if (queryResult == null) {
            String message = headers != null && headers.getRequest() != null
                    ? msgLocaleUtil.setMessage(headers.getRequest(), "YOUR_SEARCH_IS_INVALID")
                    : "YOUR_SEARCH_IS_INVALID";
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }

        return queryResult;
    }

    public String setQueryConditionUniqueUUID(Headers headers, List<UUID> uuids, int positiveStatus) {
        String queryResult = null;
        if (uuids != null && !uuids.isEmpty()) {
            if (uuids.size() > 1) {
                StringBuilder str = new StringBuilder("(");
                for (UUID uuid : uuids) {
                    if (uuid != null) {
                        str.append("'").append(uuid).append("',");
                    }
                }
                if (str.length() > 1) {
                    str = new StringBuilder(str.substring(0, str.length() - 1));
                    str.append(")");
                    queryResult = (positiveStatus == 1 ? " in " : " not in ") + str + " ";
                }
            } else if (uuids.get(0) != null) {
                queryResult = (positiveStatus == 1 ? " = " : " <> ") + "'" + uuids.get(0) + "'";
            }
        }
        if (queryResult == null) {
            String message = headers != null && headers.getRequest() != null
                    ? msgLocaleUtil.setMessage(headers.getRequest(), "YOUR_SEARCH_IS_INVALID")
                    : "YOUR_SEARCH_IS_INVALID";
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
        return queryResult;
    }

    public String setQueryConditionUniqueString(Headers headers, List<String> uniqueValues) {
        String queryResult = null;
        if (uniqueValues != null && !uniqueValues.isEmpty()) {
            if (uniqueValues.size() > 1) {
                StringBuilder str = new StringBuilder("(");
                for (String uniqueValue : uniqueValues) {
                    str.append("'").append(uniqueValue.trim().toLowerCase()).append("',");
                }
                if (str.length() > 1) {
                    str = new StringBuilder(str.substring(0, str.length() - 1));
                    str.append(")");
                    queryResult = " in " + str + " ";
                }
            } else {
                return setQueryCondition(headers, uniqueValues.get(0));
            }
        }
        if (queryResult == null) {
            String message = headers != null && headers.getRequest() != null
                    ? msgLocaleUtil.setMessage(headers.getRequest(), "YOUR_SEARCH_IS_INVALID")
                    : "YOUR_SEARCH_IS_INVALID";
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
        return queryResult;
    }
}
