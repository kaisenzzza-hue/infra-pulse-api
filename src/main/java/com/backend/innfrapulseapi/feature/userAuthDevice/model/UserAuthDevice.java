package com.backend.innfrapulseapi.feature.userAuthDevice.model;

import com.backend.innfrapulseapi.feature.device.model.Device;
import com.backend.innfrapulseapi.feature.userAuth.model.UserAuth;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Ported from monolith app/userAuthDevice/model/UserAuthDevice.java.
 *
 * The monolith referenced app/device/model/Device, which is a light reference entity in the
 * identity-service (same table / column names).
 */
@Setter
@Getter
@NoArgsConstructor
@Entity
@Table(name = "user_auth_device")
public class UserAuthDevice {
    private String referenceId;
    private String referenceCode;
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID userAuthDeviceId;
    private String userAuthDeviceCode;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_auth_id")
    private UserAuth userAuth;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "device_id")
    private Device device;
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
