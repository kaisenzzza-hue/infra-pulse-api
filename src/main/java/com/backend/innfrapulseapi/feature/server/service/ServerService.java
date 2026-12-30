package com.backend.innfrapulseapi.feature.server.service;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.feature.server.model.Server;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface ServerService {

    Map<String, Object> getServerList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting);

    Map<String, Object> getDetailByServerId(Headers headers, UUID id);

    UUID save(Headers headers, Server server);

    void updateStatus(Headers headers, UUID id, boolean enabled);

    void decommission(Headers headers, UUID id);

    List<Map<String, Object>> getCollectionHistory(Headers headers, UUID id, int limit);

    Map<String, Object> getEffectiveConfig(Headers headers, UUID id);
}
