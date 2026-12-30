package com.backend.innfrapulseapi.feature.appSystemModule.repository;

import com.backend.innfrapulseapi.feature.appSystemModule.model.AppSystemModule;
import org.springframework.data.repository.CrudRepository;

import java.util.UUID;

public interface AppSystemModuleRepository extends CrudRepository<AppSystemModule, UUID> {
}
