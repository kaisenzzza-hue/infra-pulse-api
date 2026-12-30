package com.backend.innfrapulseapi.feature.sshCredential.repository;

import com.backend.innfrapulseapi.feature.sshCredential.model.SshCredential;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface SshCredentialRepository extends JpaRepository<SshCredential, UUID> {

    @Query("SELECT c FROM SshCredential c WHERE c.id = :id AND c.deletedStatus = 0")
    Optional<SshCredential> findActiveById(@Param("id") UUID id);

    @Query("SELECT c FROM SshCredential c WHERE UPPER(c.credentialCode) = UPPER(:code) AND c.deletedStatus = 0")
    Optional<SshCredential> findActiveByCode(@Param("code") String code);
}
