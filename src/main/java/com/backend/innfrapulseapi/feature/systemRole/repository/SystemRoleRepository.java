package com.backend.innfrapulseapi.feature.systemRole.repository;

import com.backend.innfrapulseapi.feature.systemRole.model.SystemRole;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.util.UUID;

public interface SystemRoleRepository extends CrudRepository<SystemRole, UUID> {
    @Query(
            value = "select * from company_system_role " +
                    "where company_system_role_id = :systemRoleId " +
                    "and enable_status = 1 " +
                    "and deleted_status = 0",
            nativeQuery = true
    )
    SystemRole findBySystemRoleIdActive(UUID systemRoleId);

    @Query(
            value = "select * from company_system_role " +
                    "where company_system_role_id = :systemRoleId " +
                    "and deleted_status = 0",
            nativeQuery = true
    )
    SystemRole findBySystemRoleId(UUID systemRoleId);

    @Query(
            value = "select * from company_system_role " +
                    "where company_system_role_code = :systemRoleCode " +
                    "and company_system_role_id != :excludeSystemRoleId",
            nativeQuery = true
    )
    SystemRole findBySystemRoleCode(String systemRoleCode, UUID excludeSystemRoleId);

    @Query(
            value = "select * from company_system_role " +
                    "where company_system_role_code = :systemRoleCode",
            nativeQuery = true
    )
    SystemRole findBySystemRoleCode(String systemRoleCode);
}
