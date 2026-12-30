package com.backend.innfrapulseapi.feature.systemModule.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Ported from monolith app/systemModule/model/SystemModule.java.
 *
 * The monolith @ManyToOne association to UserAuth is replaced by plain UUID columns keeping the
 * original column names.
 */
@Setter
@Getter
@NoArgsConstructor
@Entity
@Table(name = "system_module")
public class SystemModule {

    private String referenceId;
    private String referenceCode;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID systemModuleId;

    private String systemModuleCode;
    private String moduleTitle;
    private LocalDateTime activeAt;
    private LocalDateTime expireAt;
    private Integer operationStatus;
    private Integer visibleStatus;
    private Integer enableStatus;
    private Integer deletedStatus;
    private String deletedRemark;

    @Column(name = "deleted_by")
    private UUID deletedBy;

    private LocalDateTime deletedAt;

    @Column(name = "created_by")
    private UUID createdBy;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @Column(name = "updated_by")
    private UUID updatedBy;

    private LocalDateTime updatedAt;
    private String groupReferenceNumber;
    @CreationTimestamp
    private LocalDateTime rowCreatedAt;
}
