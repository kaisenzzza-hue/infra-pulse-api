package com.backend.innfrapulseapi.feature.userAuth.repository;

import com.backend.innfrapulseapi.feature.userAuth.model.UserAuth;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface UserAuthRepository extends CrudRepository<UserAuth, UUID> {

    UserAuth findUserAuthByUserAuthId(UUID userAuthId);

    @Query(
            value = "select uau.* " +
                    "from user_auth as uau " +
                    "where uau.username = :username " +
                    "and (uau.active_at <= now() and (uau.expire_at > now() or uau.expire_at is null)) " +
                    "and uau.visible_status = 1 " +
                    "and uau.enable_status = 1 " +
                    "and uau.deleted_status = 0",
            nativeQuery = true
    )
    UserAuth findUserAuthActive(String username);

    @Query(
            value = "select uau.* " +
                    "from user_auth as uau " +
                    "where uau.user_auth_id = :userAuthId " +
                    "and (uau.active_at <= now() and (uau.expire_at > now() or uau.expire_at is null)) " +
                    "and uau.visible_status = 1 " +
                    "and uau.enable_status = 1 " +
                    "and uau.deleted_status = 0",
            nativeQuery = true
    )
    UserAuth findByUserAuthIdActive(UUID userAuthId);

    @Query(
            value = "select * from user_auth " +
                    "where user_auth_id = :userAuthId " +
                    "and deleted_status = 0",
            nativeQuery = true
    )
    UserAuth findByUserAuthId(UUID userAuthId);

    @Query(
            value = "select * from user_auth " +
                    "where username = :username",
            nativeQuery = true
    )
    UserAuth findByUsername(String username);

    @Query(
            value = "select * from user_auth " +
                    "where username = :username " +
                    "and user_auth_id != :excludeUserAuthId",
            nativeQuery = true
    )
    UserAuth findByUsername(String username, UUID excludeUserAuthId);
}
