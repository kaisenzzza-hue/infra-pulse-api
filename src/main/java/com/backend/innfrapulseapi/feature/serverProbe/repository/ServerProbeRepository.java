package com.backend.innfrapulseapi.feature.serverProbe.repository;

import com.backend.innfrapulseapi.feature.serverProbe.model.ServerProbe;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.util.UUID;

public interface ServerProbeRepository extends CrudRepository<ServerProbe, UUID> {

    @Query(value = "select * from server_probes where id = :id and deleted_status = 0", nativeQuery = true)
    ServerProbe findByProbeId(UUID id);

    @Query(value = "select * from server_probes where server_id = :serverId and probe_code = :probeCode and deleted_status = 0", nativeQuery = true)
    ServerProbe findByServerIdAndProbeCode(UUID serverId, String probeCode);

    @Query(value = "select * from server_probes where server_id = :serverId and probe_code = :probeCode and id != :excludeId and deleted_status = 0", nativeQuery = true)
    ServerProbe findByServerIdAndProbeCode(UUID serverId, String probeCode, UUID excludeId);
}
