package com.backend.innfrapulseapi.feature.serverProbe.model;

import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ServerProbeMapStruct {

    ServerProbe createDtoToServerProbe(ServerProbeCreateDto createDto);

    ServerProbe updateDtoToServerProbe(ServerProbeUpdateDto updateDto);
}
