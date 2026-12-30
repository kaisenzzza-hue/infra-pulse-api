package com.backend.innfrapulseapi.feature.appSystemModule.model;

import com.backend.innfrapulseapi.feature.appSystemAuthority.model.AppSystemAuthority;
import com.backend.innfrapulseapi.feature.userAuth.model.UserAuth;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Setter
@Getter
@NoArgsConstructor
@Entity
@Table(name = "company_system_module")
public class AppSystemModule {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "company_system_module_id")
    private UUID appSystemModuleId;
    @Column(name = "company_system_module_code")
    private String appSystemModuleCode;
    @OneToMany(mappedBy = "appSystemModule")
    private List<AppSystemAuthority> companySystemAuthorities;
    private String moduleTitle;
    private LocalDateTime activeAt;
    private LocalDateTime expireAt;
    private Integer operationStatus;
    private Integer visibleStatus;
    private Integer enableStatus;
    private Integer deletedStatus;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private UserAuth createdBy;
    @CreationTimestamp
    private LocalDateTime createdAt;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by")
    private UserAuth updatedBy;
    @UpdateTimestamp
    private LocalDateTime updatedAt;
    @CreationTimestamp
    private LocalDateTime rowCreatedAt;
}
