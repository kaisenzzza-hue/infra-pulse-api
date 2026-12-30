package com.backend.innfrapulseapi.feature.systemRoleAuthority.model;

import com.backend.innfrapulseapi.feature.appSystemAuthority.model.AppSystemAuthority;
import com.backend.innfrapulseapi.feature.systemRole.model.SystemRole;
import com.backend.innfrapulseapi.feature.userAuth.model.UserAuth;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Setter
@Getter
@NoArgsConstructor
@Entity
@Table(name = "company_system_role_authority")
public class SystemRoleAuthority {

    private String referenceId;
    private String referenceCode;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "company_system_role_authority_id")
    private UUID systemRoleAuthorityId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_system_role_id")
    private SystemRole systemRole;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_system_authority_id")
    private AppSystemAuthority appSystemAuthority;
    private LocalDateTime activeAt;
    private LocalDateTime expireAt;
    private Integer operationStatus;
    private Integer visibleStatus;
    private Integer enableStatus;
    private Integer deletedStatus;
    private String deletedRemark;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "deleted_by")
    private UserAuth deletedBy;
    private LocalDateTime deletedAt;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private UserAuth createdBy;
    private LocalDateTime createdAt;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by")
    private UserAuth updatedBy;
    private LocalDateTime updatedAt;
    private String groupReferenceNumber;
    @CreationTimestamp
    private LocalDateTime rowCreatedAt;
}
