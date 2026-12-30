package com.backend.innfrapulseapi.feature.userAuthSystemRole.model;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface UserAuthSystemRoleMapStruct {

    @Mapping(target = "systemRole.systemRoleId", source = "systemRoleId")
    UserAuthSystemRole userAuthSystemRoleSaveDtoToUserAuthSystemRole(UserAuthSystemRoleSaveDto userAuthSystemRoleSaveDto);

}
