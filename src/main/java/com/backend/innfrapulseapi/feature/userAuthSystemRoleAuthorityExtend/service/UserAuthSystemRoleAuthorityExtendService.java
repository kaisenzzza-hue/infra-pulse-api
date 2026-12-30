package com.backend.innfrapulseapi.feature.userAuthSystemRoleAuthorityExtend.service;

import com.backend.innfrapulseapi.feature.userAuthSystemRoleAuthorityExtend.model.UserAuthSystemRoleAuthorityExtend;
import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.excel.Column;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface UserAuthSystemRoleAuthorityExtendService {

     Map<String, Object> getList(Headers headers, Map<String, Object> filter, List<String> field, List<Map<String, String>> sorting);

     Map<String, Object> getListExport(Headers headers, Map<String, Object> filter, List<String> field, List<Map<String, String>> sorting, List<Column> columnData);

     UUID save(Headers headers, UserAuthSystemRoleAuthorityExtend userAuthSystemRoleAuthorityExtend);

     void saveAll(Headers headers, List<UserAuthSystemRoleAuthorityExtend> userAuthSystemRoleAuthorityExtends, List<UUID> deletedUserAuthSystemRoleExtendIds);

     Map<String, Object> getDetailByUserAuthSystemRoleAuthorityExtendId(Headers headers, UUID userAuthSystemRoleAuthorityExtendId);
}
