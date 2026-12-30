package com.backend.innfrapulseapi.feature.userAuthLoginHistory.service;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.Paginate;
import com.backend.innfrapulseapi.base.excel.Column;
import com.backend.innfrapulseapi.feature.userAuthLoginHistory.model.UserAuthLoginHistory;
import com.backend.innfrapulseapi.feature.userAuthLoginHistory.model.UserAuthLoginHistoryMapStruct;
import com.backend.innfrapulseapi.feature.userAuthLoginHistory.repository.UserAuthLoginHistoryDao;
import com.backend.innfrapulseapi.feature.userAuthLoginHistory.repository.UserAuthLoginHistoryRepository;
import com.backend.innfrapulseapi.util.AppUtil;
import com.backend.innfrapulseapi.util.AuthUtil;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
import com.backend.innfrapulseapi.util.SqlUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class UserAuthLoginHistoryServiceImpl implements UserAuthLoginHistoryService {

    private final AppUtil appUtil;
    private final AuthUtil authUtil;
    private final SqlUtil sqlUtil;
    private final MsgLocaleUtil msgLocaleUtil;
    private final UserAuthLoginHistoryDao userAuthLoginHistoryDao;
    private final UserAuthLoginHistoryRepository userAuthLoginHistoryRepository;
    private final UserAuthLoginHistoryMapStruct userAuthLoginHistoryMapStruct;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public Map<String, Object> getList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {

        int pageNum = (int) filter.get("pageNum");
        int pageSize = (int) filter.get("pageSize");

        int total = pageSize > 0 ? userAuthLoginHistoryDao.countListing(headers, filter, fields, sorting) : 0;
        List<Map<String, Object>> userAuthLoginHistory = userAuthLoginHistoryDao.getList(headers, filter, fields, sorting);
        return Paginate.starPage(pageNum, pageSize, (total > 0 ? total : userAuthLoginHistory.size()), userAuthLoginHistory);
    }

    @Override
    public Map<String, Object> getListExport(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting, List<Column> columnData){

        // Match Data & Columns
        List<Map<String, Object>> rowData = new ArrayList<>();


        Map<String, Object> exportData = new LinkedHashMap<>();
        exportData.put("columnData", columnData);
        exportData.put("rowData", rowData);

        return exportData;
    }

    @Override
    public Map<String, Object> getDetailByUserAuthLoginHistoryId(Headers headers, UUID userAuthLoginHistoryId) {
        return userAuthLoginHistoryDao.getDetailByUserAuthLoginHistoryId(headers, userAuthLoginHistoryId);
    }

    @Override
    @Transactional
    public UUID save(Headers headers, UserAuthLoginHistory userAuthLoginHistory) {


        return null;

    }

}
