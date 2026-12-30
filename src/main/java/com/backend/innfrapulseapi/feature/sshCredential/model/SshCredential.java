package com.backend.innfrapulseapi.feature.sshCredential.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Setter
@Getter
@NoArgsConstructor
@Entity
@Table(name = "ssh_credentials")
public class SshCredential {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "credential_code", nullable = false, unique = true, length = 80)
    private String credentialCode;

    @Column(name = "credential_name", nullable = false, length = 150)
    private String credentialName;

    @Column(name = "auth_type", nullable = false, length = 30)
    private String authType; // PRIVATE_KEY | PASSWORD

    @Column(name = "private_key_path", length = 255)
    private String privateKeyPath;

    @Column(name = "private_key_content_encrypted", columnDefinition = "TEXT")
    private String privateKeyContentEncrypted;

    @Column(name = "passphrase_encrypted", columnDefinition = "TEXT")
    private String passphraseEncrypted;

    @Column(name = "password_encrypted", columnDefinition = "TEXT")
    private String passwordEncrypted;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private Boolean enabled = true;

    @Column(name = "deleted_status", nullable = false)
    private Integer deletedStatus = 0;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "updated_by")
    private UUID updatedBy;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
