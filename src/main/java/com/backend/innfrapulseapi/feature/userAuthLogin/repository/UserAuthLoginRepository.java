package com.backend.innfrapulseapi.feature.userAuthLogin.repository;

import com.backend.innfrapulseapi.feature.userAuthLogin.model.UserAuthLogin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface UserAuthLoginRepository extends JpaRepository<UserAuthLogin, UUID> {

    /**
     * The identity-service stores the token hashed. Rows whose deleted_status is NULL are
     * still considered active (the column is not always populated), therefore the deleted
     * filter accepts both 0 and NULL.
     */
    @Query(
            value = "select * from user_auth_login " +
                    "where auth_token = :authToken " +
                    "and enable_status = 1 " +
                    "and (deleted_status = 0 or deleted_status is null) " +
                    "limit 1",

            nativeQuery = true
    )
    UserAuthLogin findByAuthToken(String authToken);

    @Modifying
    @Query(
            value = "delete from user_auth_login " +
                    "where auth_token = :authToken ",
            nativeQuery = true
    )
    Integer permanentDeleteByAuthToken(String authToken);

    @Modifying
    @Query(
            value = "delete from user_auth_login " +
                    "where user_auth_id = :userAuthId ",
            nativeQuery = true
    )
    Integer permanentDeleteByUserAuthId(UUID userAuthId);

    @Modifying
    @Query(
            value = "delete from user_auth_login " +
                    "where user_auth_device_id in (:userAuthDeviceIds) ",
            nativeQuery = true
    )
    Integer permanentDeleteByUserAuthDeviceIds(List<UUID> userAuthDeviceIds);

    /**
     * Looks up the session that owns a refresh token. The refresh token is stored hashed
     * (HMAC-SHA256 hex), so the caller has to hash the token before the lookup.
     */
    @Query(
            value = "select * from user_auth_login " +
                    "where refresh_token = :refreshToken " +
                    "and enable_status = 1 " +
                    "and (deleted_status = 0 or deleted_status is null) " +
                    "and revoked_at is null " +
                    "limit 1",
            nativeQuery = true
    )
    UserAuthLogin findByRefreshToken(String refreshToken);

    @Modifying
    @Query(
            value = "update user_auth_login " +
                    "set revoked_at = now(), enable_status = 0 " +
                    "where user_auth_id = :userAuthId",
            nativeQuery = true
    )
    Integer revokeAllByUserAuthId(UUID userAuthId);

}
