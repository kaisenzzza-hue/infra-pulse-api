package com.backend.innfrapulseapi.feature.userAuthLoginHistory.service;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.excel.Column;
import com.backend.innfrapulseapi.feature.userAuthLoginHistory.model.UserAuthLoginHistory;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface UserAuthLoginHistoryService {

     Map<String, Object> getList(Headers headers, Map<String, Object> filter, List<String> field, List<Map<String, String>> sorting);

     Map<String, Object> getListExport(Headers headers, Map<String, Object> filter, List<String> field, List<Map<String, String>> sorting, List<Column> columnData);

     UUID save(Headers headers, UserAuthLoginHistory userAuthLoginHistory);

     Map<String, Object> getDetailByUserAuthLoginHistoryId(Headers headers, UUID userAuthLoginHistoryId);
}
