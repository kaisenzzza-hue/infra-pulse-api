package com.backend.innfrapulseapi.feature.server.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@Setter
@Getter
@NoArgsConstructor
@Entity
@Table(name = "servers")
public class Server {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "group_id")
    private UUID groupId;

    @Column(name = "template_id")
    private UUID templateId;

    @Column(name = "server_code", nullable = false, unique = true, length = 80)
    private String serverCode;

    @Column(name = "server_name", nullable = false, length = 150)
    private String serverName;

    @Column(name = "hostname", length = 255)
    private String hostname;

    @JdbcTypeCode(SqlTypes.INET)
    @Column(name = "vpn_ip", nullable = false, columnDefinition = "inet")
    private String vpnIp;

    @Column(name = "ssh_port", nullable = false)
    private Integer sshPort = 22;

    @Column(name = "environment", nullable = false, length = 40)
    private String environment;

    @Column(name = "operating_system", length = 100)
    private String operatingSystem;

    @Column(name = "location", length = 150)
    private String location;

    @Column(name = "ssh_username", nullable = false, length = 100)
    private String sshUsername;

    @Column(name = "credential_reference", nullable = false, length = 255)
    private String credentialReference;

    @Column(name = "collection_interval_seconds", nullable = false)
    private Integer collectionIntervalSeconds = 60;

    @Column(name = "connect_timeout_ms", nullable = false)
    private Integer connectTimeoutMs = 5000;

    @Column(name = "command_timeout_ms", nullable = false)
    private Integer commandTimeoutMs = 10000;

    @Column(name = "enabled", nullable = false)
    private Boolean enabled = true;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "UNKNOWN";

    @Column(name = "monitoring_enabled_at")
    private OffsetDateTime monitoringEnabledAt;

    @Column(name = "decommissioned_at")
    private OffsetDateTime decommissionedAt;

    @Column(name = "owner_team")
    private String ownerTeam;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "tags", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> tags = Map.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "inventory", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> inventory = Map.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "check_overrides", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> checkOverrides = Map.of();

    @Column(name = "last_seen_at")
    private OffsetDateTime lastSeenAt;

    @Column(name = "last_collection_at")
    private OffsetDateTime lastCollectionAt;

    @Column(name = "last_success_at")
    private OffsetDateTime lastSuccessAt;

    @Column(name = "deleted_status", nullable = false)
    private Integer deletedStatus = 0;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "updated_by")
    private UUID updatedBy;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
