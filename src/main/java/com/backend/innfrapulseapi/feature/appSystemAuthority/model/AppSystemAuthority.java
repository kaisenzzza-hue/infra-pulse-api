package com.backend.innfrapulseapi.feature.appSystemAuthority.model;

import com.backend.innfrapulseapi.feature.appSystemAuthorityPlatform.model.AppSystemAuthorityPlatform;
import com.backend.innfrapulseapi.feature.appSystemModule.model.AppSystemModule;
import com.backend.innfrapulseapi.feature.systemAuthority.model.SystemAuthority;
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
@Table(name = "company_system_authority")
public class AppSystemAuthority {

    private String referenceId;
    private String referenceCode;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "company_system_authority_id")
    private UUID appSystemAuthorityId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_system_module_id")
    private AppSystemModule appSystemModule;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "system_authority_id")
    private SystemAuthority systemAuthority;

    private String authorityTitle;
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
    private String groupReferenceNumber;
    @CreationTimestamp
    private LocalDateTime rowCreatedAt;

    @OneToMany(mappedBy = "appSystemAuthority")
    private List<AppSystemAuthorityPlatform> appSystemAuthorityPlatforms;

    @Transient
    private List<UUID> deletedAppSystemAuthorityPlatformIds;
}
