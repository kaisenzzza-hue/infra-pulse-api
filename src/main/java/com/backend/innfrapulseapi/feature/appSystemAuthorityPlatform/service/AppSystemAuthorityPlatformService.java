package com.backend.innfrapulseapi.feature.appSystemAuthorityPlatform.service;

import com.backend.innfrapulseapi.feature.appSystemAuthorityPlatform.model.AppSystemAuthorityPlatform;
import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.excel.Column;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface AppSystemAuthorityPlatformService {

     Map<String, Object> getList(Headers headers, Map<String, Object> filter, List<String> field, List<Map<String, String>> sorting);

     Map<String, Object> getListExport(Headers headers, Map<String, Object> filter, List<String> field, List<Map<String, String>> sorting, List<Column> columnData);

     void saveAll(Headers headers, List<AppSystemAuthorityPlatform> appSystemAuthorityPlatforms, List<UUID> deletedAppSystemAuthorityPlatformIds);
     UUID save(Headers headers, AppSystemAuthorityPlatform appSystemAuthorityPlatform);

     Map<String, Object> getDetailByAppSystemAuthorityPlatformId(Headers headers, UUID appSystemAuthorityPlatformId);
}
