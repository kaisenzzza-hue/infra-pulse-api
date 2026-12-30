package com.backend.innfrapulseapi.feature.monitoringTemplate.repository;

import com.backend.innfrapulseapi.feature.monitoringTemplate.model.MonitoringTemplate;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.util.UUID;

public interface MonitoringTemplateRepository extends CrudRepository<MonitoringTemplate, UUID> {

    @Query(
            value = "select * from monitoring_templates where id = :id and deleted_status = 0",
            nativeQuery = true
    )
    MonitoringTemplate findByTemplateId(UUID id);

    @Query(
            value = "select coalesce(max(revision), 0) from monitoring_templates where code = :code and deleted_status = 0",
            nativeQuery = true
    )
    Integer findMaxRevisionByCode(String code);
}
