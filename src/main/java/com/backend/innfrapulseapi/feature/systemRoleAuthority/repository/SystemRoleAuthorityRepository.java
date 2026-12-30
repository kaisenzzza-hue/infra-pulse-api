package com.backend.innfrapulseapi.feature.systemRoleAuthority.repository;

import com.backend.innfrapulseapi.feature.systemRoleAuthority.model.SystemRoleAuthority;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface SystemRoleAuthorityRepository extends CrudRepository<SystemRoleAuthority, UUID> {

    @Query(
            value = "select * from company_system_role_authority " +
                    "where company_system_role_authority_id = :systemRoleAuthorityId " +
                    "and enable_status = 1 " +
                    "and deleted_status = 0",
            nativeQuery = true
    )
    SystemRoleAuthority findBySystemRoleAuthorityId(UUID systemRoleAuthorityId);

    @Query(
            value = "select * from company_system_role_authority " +
                    "where company_system_role_id = :systemRoleId " +
                    "and company_system_authority_id = :appSystemAuthorityId " +
                    "and enable_status = 1 " +
                    "and deleted_status = 0 " +
                    "limit 1",
            nativeQuery = true
    )
    SystemRoleAuthority findAppSystemAuthorityExistInSystemRole(UUID systemRoleId, UUID appSystemAuthorityId);

    @Modifying
    @Query(
            value = "update company_system_role_authority " +
                    "set deleted_by = :deletedBy, " +
                    "deleted_at = :deletedAt, " +
                    "operation_status = 0, " +
                    "visible_status = 0, " +
                    "enable_status = 0, " +
                    "deleted_status = 1 " +
                    "where company_system_role_authority_id in (:systemRoleAuthorityIds) " +
                    "and enable_status = 1 " +
                    "and deleted_status = 0",
            nativeQuery = true
    )
    Integer deleteBySystemRoleAuthorityIds(List<UUID> systemRoleAuthorityIds, UUID deletedBy, LocalDateTime deletedAt);

}
