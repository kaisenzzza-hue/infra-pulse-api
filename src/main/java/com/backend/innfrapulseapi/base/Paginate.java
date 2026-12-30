package com.backend.innfrapulseapi.base;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Paginate {
    public static Map<String, Object> starPage(Integer pageNum, Integer pageSize, Integer total, List<Map<String, Object>> dataList) {
        Map<String, Object> data = new LinkedHashMap<>();
        pageSize = (pageSize == null || pageSize == 0) ? (total != null && total > 0 ? total : 1) : pageSize;
        int currentTotal = total != null ? total : 0;
        int pages = pageSize > 0 ? ((currentTotal / pageSize) + ((currentTotal % pageSize) > 0 ? 1 : 0)) : 1;

        data.put("data", dataList);
        data.put("total", currentTotal);
        data.put("currentPage", pageNum != null ? pageNum : 1);
        data.put("perPage", pageSize);
        data.put("lastPage", pages);
        return data;
    }
}
