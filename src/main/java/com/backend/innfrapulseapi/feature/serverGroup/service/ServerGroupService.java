package com.backend.innfrapulseapi.feature.serverGroup.service;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.feature.serverGroup.model.ServerGroup;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface ServerGroupService {

    Map<String, Object> getServerGroupList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting);

    Map<String, Object> getDetailByServerGroupId(Headers headers, UUID id);

    UUID save(Headers headers, ServerGroup serverGroup);
}
