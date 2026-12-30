package com.backend.innfrapulseapi.feature.auditLog.repository;

import com.backend.innfrapulseapi.feature.auditLog.model.AuditLog;
import org.springframework.data.repository.CrudRepository;

public interface AuditLogRepository extends CrudRepository<AuditLog, Long> {
}
