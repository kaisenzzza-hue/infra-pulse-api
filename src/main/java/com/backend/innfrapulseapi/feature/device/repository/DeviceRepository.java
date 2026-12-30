package com.backend.innfrapulseapi.feature.device.repository;

import com.backend.innfrapulseapi.feature.device.model.Device;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface DeviceRepository extends JpaRepository<Device, UUID> {
}
