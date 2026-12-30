package com.backend.innfrapulseapi.feature.maintenanceWindow.repository;

import com.backend.innfrapulseapi.feature.maintenanceWindow.model.MaintenanceWindow;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.util.UUID;

public interface MaintenanceWindowRepository extends CrudRepository<MaintenanceWindow, UUID> {

    @Query(value = "select * from maintenance_windows where id = :id", nativeQuery = true)
    MaintenanceWindow findByWindowId(UUID id);

    @Query(value = "select count(*) > 0 from maintenance_windows mw " +
            "left join servers s on s.id = :serverId " +
            "where mw.cancelled_at is null " +
            "and now() >= mw.starts_at and now() < mw.ends_at " +
            "and (mw.server_id = :serverId or (s.group_id is not null and mw.group_id = s.group_id))",
            nativeQuery = true)
    boolean isServerInMaintenance(UUID serverId);
}
