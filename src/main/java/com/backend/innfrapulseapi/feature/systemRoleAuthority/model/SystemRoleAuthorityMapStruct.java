package com.backend.innfrapulseapi.feature.systemRoleAuthority.model;


import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SystemRoleAuthorityMapStruct {

    @Mapping(target = "appSystemAuthority.appSystemAuthorityId", source = "appSystemAuthorityId")
    SystemRoleAuthority SystemRoleAuthorityCreateDtoToSystemRoleAuthority (SystemRoleAuthoritySaveDto createDto);
}
