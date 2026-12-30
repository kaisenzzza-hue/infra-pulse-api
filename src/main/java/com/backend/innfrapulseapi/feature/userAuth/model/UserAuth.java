package com.backend.innfrapulseapi.feature.userAuth.model;

import com.backend.innfrapulseapi.feature.userDepartment.model.UserDepartment;
import com.backend.innfrapulseapi.feature.userPosition.model.UserPosition;
import com.backend.innfrapulseapi.feature.fileManager.model.FileManager;
import com.backend.innfrapulseapi.feature.userAuthSystemRole.model.UserAuthSystemRole;
import com.backend.innfrapulseapi.feature.userAuthSystemRoleAuthorityExtend.model.UserAuthSystemRoleAuthorityExtend;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Ported from monolith app/userAuth/model/UserAuth.java.
 *
 * The monolith referenced app/company, app/subCompany, app/branch, app/userPosition,
 * app/userDepartment and app/fileManager. Those are now light reference entities in the
 * identity-service (same table / column names), so the association types and names are kept.
 */
@Setter
@Getter
@NoArgsConstructor
@Entity
@Table(name = "user_auth")
public class UserAuth {

    private String referenceId;
    private String referenceCode;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID userAuthId;
    private String userAuthCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_user_position_id")
    private UserPosition userPosition;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_user_department_id")
    private UserDepartment userDepartment;

    private String accountNumber;
    private String staffId;
    private String firstName;
    private String lastName;
    private String fullName;
    private String gender;
    private String contactPhone;

    @Column(name = "tl_chat_secret_id")
    private String tlChatSecretId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_image_id")
    private FileManager profileImage;

    private String username;
    private String password;
    private String secretPassword;
    private Integer forceChangePassword;
    private Integer allowChangePassword;
    private Integer passwordExpireInSecond;
    private LocalDateTime passwordExpireAt;
    private LocalDateTime lastChangePasswordAt;
    private LocalDateTime lastLoginAt;
    private LocalDateTime activatedLoginAt;
    private LocalDateTime operationActiveAt;
    private LocalDateTime operationExpireAt;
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

    @OneToMany(mappedBy = "userAuth", fetch = FetchType.LAZY)
    private List<UserAuthSystemRole> userAuthSystemRoles;

    @OneToMany(mappedBy = "userAuth", fetch = FetchType.LAZY)
    private List<UserAuthSystemRoleAuthorityExtend> userAuthSystemRoleAuthorityExtends;

    @Transient
    private List<UUID> deletedUserAuthSystemRoleIds;

    @Transient
    private List<UUID> deletedUserAuthSystemRoleExtendIds;

    @Transient
    private String authPassword;

}
