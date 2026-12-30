package com.backend.innfrapulseapi.feature.userAuthLogin.model;

import com.backend.innfrapulseapi.feature.device.model.Device;
import com.backend.innfrapulseapi.feature.userAuth.model.UserAuth;
import com.backend.innfrapulseapi.feature.userAuthDevice.model.UserAuthDevice;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Ported from monolith app/userAuthLogin/model/UserAuthLogin.java.
 *
 * The identity-service adds the refresh-token session fields (refreshToken / familyId /
 * replacedBy / expiresAt / revokedAt) and the device descriptor columns (deviceName /
 * devicePlatform) on top of the monolith fields. The auth_token lookup used by
 * HeaderUtil / TokenValidInterceptor treats a session as invalid when revokedAt is set, so
 * revokedAt must stay null for a live session.
 */
@Setter
@Getter
@NoArgsConstructor
@Entity
@Table(name = "user_auth_login")
public class UserAuthLogin {
    private String referenceId;
    private String referenceCode;
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID userAuthLoginId;
    private String userAuthLoginCode;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_auth_id")
    private UserAuth userAuth;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_auth_device_id")
    private UserAuthDevice userAuthDevice;
    /**
     * The device of the session. The identity-service migration does not create a device_id
     * column on user_auth_login (the device is reached through user_auth_device -> device), so
     * the association is kept transient.
     */
    @Transient
    private Device device;
    private String authTokenType;
    private String authToken;
    private String refreshToken;
    private UUID familyId;
    private UUID replacedBy;
    private LocalDateTime expiresAt;
    private LocalDateTime revokedAt;
    private LocalDateTime authActiveAt;
    private LocalDateTime logInAt;
    private LocalDateTime logOutAt;
    private String ipAddress;
    /**
     * The device descriptor of the session. The user_auth_login table of the identity-service
     * migration (V1) does not carry those columns (the device is stored through
     * user_auth_device -> device), so they are kept as transient session attributes.
     */
    @Transient
    private String deviceName;
    @Transient
    private String devicePlatform;
    private Double latitude;
    private Double longitude;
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
}
