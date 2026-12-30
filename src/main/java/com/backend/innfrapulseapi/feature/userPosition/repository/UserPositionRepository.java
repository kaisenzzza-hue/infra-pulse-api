package com.backend.innfrapulseapi.feature.userPosition.repository;

import com.backend.innfrapulseapi.feature.userPosition.model.UserPosition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface UserPositionRepository extends JpaRepository<UserPosition, UUID> {
}
