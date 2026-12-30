package com.backend.innfrapulseapi.feature.serverGroup.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.OffsetDateTime;
import java.util.UUID;

@Setter
@Getter
@NoArgsConstructor
@Entity
@Table(name = "server_groups")
public class ServerGroup {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "group_code", nullable = false, unique = true, length = 80)
    private String groupCode;

    @Column(name = "group_name", nullable = false, length = 150)
    private String groupName;

    @Column(name = "description")
    private String description;

    @Column(name = "enable_status", nullable = false)
    private Integer enableStatus = 1;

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
