package com.backend.innfrapulseapi.feature.incident.repository;

import com.backend.innfrapulseapi.feature.incident.model.IncidentHistory;
import org.springframework.data.repository.CrudRepository;

public interface IncidentHistoryRepository extends CrudRepository<IncidentHistory, Long> {
}
