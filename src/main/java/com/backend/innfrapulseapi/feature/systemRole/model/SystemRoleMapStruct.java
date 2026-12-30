package com.backend.innfrapulseapi.feature.systemRole.model;

import com.backend.innfrapulseapi.feature.systemRoleAuthority.model.SystemRoleAuthorityMapStruct;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE, uses = {SystemRoleAuthorityMapStruct.class})
public interface SystemRoleMapStruct {

    SystemRole systemRoleCreateDtoToSystemRole(SystemRoleCreateDto systemRoleCreateDto);
    SystemRole systemRoleUpdateDtoToSystemRole(SystemRoleUpdateDto systemRoleUpdateDto);
}
