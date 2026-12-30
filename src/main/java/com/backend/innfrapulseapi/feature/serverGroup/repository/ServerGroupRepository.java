package com.backend.innfrapulseapi.feature.serverGroup.repository;

import com.backend.innfrapulseapi.feature.serverGroup.model.ServerGroup;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.util.UUID;

public interface ServerGroupRepository extends CrudRepository<ServerGroup, UUID> {

    @Query(
            value = "select * from server_groups where id = :id and deleted_status = 0",
            nativeQuery = true
    )
    ServerGroup findByServerGroupId(UUID id);

    @Query(
            value = "select * from server_groups where id = :id and enable_status = 1 and deleted_status = 0",
            nativeQuery = true
    )
    ServerGroup findByServerGroupIdActive(UUID id);

    @Query(
            value = "select * from server_groups where group_code = :groupCode and deleted_status = 0",
            nativeQuery = true
    )
    ServerGroup findByGroupCode(String groupCode);

    @Query(
            value = "select * from server_groups where group_code = :groupCode and id != :excludeId and deleted_status = 0",
            nativeQuery = true
    )
    ServerGroup findByGroupCode(String groupCode, UUID excludeId);
}
