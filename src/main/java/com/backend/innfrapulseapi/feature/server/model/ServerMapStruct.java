package com.backend.innfrapulseapi.feature.server.model;

import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ServerMapStruct {

    Server serverCreateDtoToServer(ServerCreateDto createDto);

    Server serverUpdateDtoToServer(ServerUpdateDto updateDto);
}
