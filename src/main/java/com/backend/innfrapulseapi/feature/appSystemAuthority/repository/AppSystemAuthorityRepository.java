package com.backend.innfrapulseapi.feature.appSystemAuthority.repository;

import com.backend.innfrapulseapi.feature.appSystemAuthority.model.AppSystemAuthority;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.util.Optional;
import java.util.UUID;

public interface AppSystemAuthorityRepository extends CrudRepository<AppSystemAuthority, UUID> {
    Optional<AppSystemAuthority> findAppSystemAuthorityByAppSystemAuthorityId(UUID appSystemAuthorityId);

    @Query(
            value = "select * from company_system_authority " +
                    "where company_system_authority_id = :appSystemAuthorityId " +
                    "and enable_status = 1 " +
                    "and deleted_status = 0",
            nativeQuery = true
    )
    AppSystemAuthority findByAppSystemAuthorityIdActive(UUID appSystemAuthorityId);

    @Query(
            value = "select * from company_system_authority " +
                    "where company_system_authority_id = :appSystemAuthorityId " +
                    "and deleted_status = 0",
            nativeQuery = true
    )
    AppSystemAuthority findByAppSystemAuthorityId(UUID appSystemAuthorityId);
}
