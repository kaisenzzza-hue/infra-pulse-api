package com.backend.innfrapulseapi.feature.userAuthSystemRoleAuthorityExtend.model;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface UserAuthSystemRoleAuthorityExtendMapStruct {

     UserAuthSystemRoleAuthorityExtend userAuthSystemRoleAuthorityExtendCreateDtoToUserAuthSystemRoleAuthorityExtend(UserAuthSystemRoleAuthorityExtendCreateDto userAuthSystemRoleAuthorityExtendCreateDto);

     UserAuthSystemRoleAuthorityExtend userAuthSystemRoleAuthorityExtendUpdateDtoToUserAuthSystemRoleAuthorityExtend(UserAuthSystemRoleAuthorityExtendUpdateDto userAuthSystemRoleAuthorityExtendUpdateDto);

     @Mapping(target = "appSystemAuthority.appSystemAuthorityId", source = "appSystemAuthorityId")
     UserAuthSystemRoleAuthorityExtend userAuthSystemRoleAuthorityExtendSaveDtoToUserAuthSystemRoleAuthorityExtend(UserAuthSystemRoleAuthorityExtendSaveDto userAuthSystemRoleAuthorityExtendSaveDto);

}
