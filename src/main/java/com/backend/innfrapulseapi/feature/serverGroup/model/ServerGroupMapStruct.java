package com.backend.innfrapulseapi.feature.serverGroup.model;

import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface ServerGroupMapStruct {

    ServerGroup serverGroupCreateDtoToServerGroup(ServerGroupCreateDto createDto);

    ServerGroup serverGroupUpdateDtoToServerGroup(ServerGroupUpdateDto updateDto);
}
