package com.backend.innfrapulseapi.feature.serverProbe.service;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.feature.serverProbe.model.ServerProbe;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface ServerProbeService {

    Map<String, Object> getProbeList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting);

    Map<String, Object> getDetailByProbeId(Headers headers, UUID id);

    UUID save(Headers headers, ServerProbe probe);
}
