package com.backend.innfrapulseapi.feature.userDepartment.model;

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
 * Light reference entity ported from monolith app/userDepartment/model/UserDepartment.java.
 *
 * The monolith @ManyToOne associations to Company, SystemUserDepartment and UserAuth are replaced by
 * plain UUID columns keeping the original column names.
 */
@Setter
@Getter
@NoArgsConstructor
@Entity
@Table(name = "company_user_department")
public class UserDepartment {

    private String referenceId;
    private String referenceCode;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "company_user_department_id")
    private UUID userDepartmentId;

    @Column(name = "company_user_department_code")
    private String userDepartmentCode;

    @Column(name = "system_user_department_id")
    private UUID systemUserDepartmentId;

    private String userDepartmentTitle;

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
