package com.backend.innfrapulseapi.feature.server.repository;

import com.backend.innfrapulseapi.feature.server.model.Server;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.UUID;

public interface ServerRepository extends CrudRepository<Server, UUID> {

    @Query(
            value = "select * from servers where id = :id and deleted_status = 0",
            nativeQuery = true
    )
    Server findByServerId(UUID id);

    @Query(
            value = "select * from servers where server_code = :serverCode and deleted_status = 0",
            nativeQuery = true
    )
    Server findByServerCode(String serverCode);

    @Query(
            value = "select * from servers where server_code = :serverCode and id != :excludeId and deleted_status = 0",
            nativeQuery = true
    )
    Server findByServerCode(String serverCode, UUID excludeId);

    @Query(
            value = "select * from servers where enabled = true and deleted_status = 0",
            nativeQuery = true
    )
    List<Server> findAllEnabled();
}
