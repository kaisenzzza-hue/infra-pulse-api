package com.backend.innfrapulseapi.feature.incident.service;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.feature.incident.model.IncidentActionDto;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface IncidentService {

    Map<String, Object> getIncidentList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting);

    Map<String, Object> getDetailByIncidentId(Headers headers, UUID id);

    Long acknowledge(Headers headers, IncidentActionDto actionDto);

    Long resolve(Headers headers, IncidentActionDto actionDto);

    Long assign(Headers headers, IncidentActionDto actionDto);

    Long addNote(Headers headers, IncidentActionDto actionDto);
}
