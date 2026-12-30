package com.backend.innfrapulseapi.feature.authDevice.repository;

import com.backend.innfrapulseapi.feature.authDevice.model.AuthDevice;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface AuthDeviceRepository extends CrudRepository<AuthDevice, UUID> {

}
