package com.backend.innfrapulseapi.feature.incident.repository;

import com.backend.innfrapulseapi.feature.incident.model.Incident;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.util.UUID;

public interface IncidentRepository extends CrudRepository<Incident, UUID> {

    @Query(value = "select * from incidents where id = :id", nativeQuery = true)
    Incident findByIncidentId(UUID id);

    @Query(value = "select * from incidents where fingerprint = :fingerprint and status in ('OPEN', 'ACKNOWLEDGED', 'INVESTIGATING')", nativeQuery = true)
    Incident findActiveByFingerprint(String fingerprint);
}
