package com.backend.innfrapulseapi.feature.appSystemAuthorityPlatform.repository;

import com.backend.innfrapulseapi.feature.appSystemAuthorityPlatform.model.AppSystemAuthorityPlatform;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
@Repository
public interface AppSystemAuthorityPlatformRepository extends CrudRepository<AppSystemAuthorityPlatform, UUID>{
   @Query(
           value = "select * from company_system_authority_platform " +
                   "where company_system_authority_platform_id = :appSystemAuthorityPlatformId " +
                   "and deleted_status = 0",
           nativeQuery = true
   )
   AppSystemAuthorityPlatform findByAppSystemAuthorityPlatformId(UUID appSystemAuthorityPlatformId);

   @Query(
           value = "select * from company_system_authority_platform " +
                   "where company_system_authority_id = :appSystemAuthorityId " +
                   "and authority_platform_code = :authorityPlatformCode " +
                   "and enable_status = 1 " +
                   "and deleted_status = 0",
           nativeQuery = true
   )
   AppSystemAuthorityPlatform findAppSystemAuthorityExist(UUID appSystemAuthorityId, String authorityPlatformCode);

   @Modifying
   @Query(
           value = "update company_system_authority_platform " +
                   "set deleted_by = :deletedBy, " +
                   "deleted_at = :deletedAt, " +
                   "operation_status = 0, " +
                   "visible_status = 0, " +
                   "enable_status = 0, " +
                   "deleted_status = 1 " +
                   "where company_system_authority_platform_id in (:appSystemAuthorityPlatformId) " +
                   "and deleted_status = 0",
           nativeQuery = true
   )
   Integer deleteByAppSystemAuthorityPlatformIds(List<UUID> appSystemAuthorityPlatformId, UUID deletedBy, LocalDateTime deletedAt);
}
