package com.backend.innfrapulseapi.feature.systemRole.model;

import com.backend.innfrapulseapi.feature.systemRoleAuthority.model.SystemRoleAuthority;
import com.backend.innfrapulseapi.feature.userAuth.model.UserAuth;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Setter
@Getter
@NoArgsConstructor
@Entity
@Table(name = "company_system_role")
public class SystemRole {

    private String referenceId;
    private String referenceCode;
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "company_system_role_id")
    private UUID systemRoleId;
    @Column(name = "company_system_role_code")
    private String systemRoleCode;
    private String roleTitle;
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
    @CreationTimestamp
    private LocalDateTime createdAt;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by")
    private UserAuth updatedBy;
    private LocalDateTime updatedAt;
    @CreationTimestamp
    private LocalDateTime rowCreatedAt;

    @OneToMany(mappedBy = "systemRole")
    private List<SystemRoleAuthority> systemRoleAuthorities;

    @Transient
    private List<UUID> deletedSystemRoleAuthorityIds;
}
