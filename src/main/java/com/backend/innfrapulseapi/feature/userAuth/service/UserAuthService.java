package com.backend.innfrapulseapi.feature.userAuth.service;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.excel.Column;
import com.backend.innfrapulseapi.feature.userAuth.model.UserAuth;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface UserAuthService {

    UUID save(Headers headers, UserAuth userAuth);
    Map<String, Object> getList(Headers headers, Map<String, Object> filter, List<String> field, List<Map<String, String>> sorting);
    Map<String, Object> getDetailByUserAuthId(Headers headers, UUID userAuthId);
    Map<String, Object> getListingExport(Headers headers, Map<String, Object> filter, List<String> field, List<Map<String, String>> sorting, List<Column> columnData);
}
