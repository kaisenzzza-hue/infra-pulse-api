package com.backend.innfrapulseapi.feature.userAuth.model;

import com.backend.innfrapulseapi.feature.userAuthSystemRole.model.UserAuthSystemRoleMapStruct;
import com.backend.innfrapulseapi.feature.userAuthSystemRoleAuthorityExtend.model.UserAuthSystemRoleAuthorityExtendMapStruct;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE, uses = {
        UserAuthSystemRoleMapStruct.class,
        UserAuthSystemRoleAuthorityExtendMapStruct.class
    }
)
public interface UserAuthMapStruct {

    @Mapping(target = "userPosition.userPositionId", source = "userPositionId")
    @Mapping(target = "userDepartment.userDepartmentId", source = "userDepartmentId")
    @Mapping(target = "profileImage.fileManagerId", source = "profileImageId")
    UserAuth userAuthCreateDtoToUserAuth(UserAuthCreateDto userAuthCreateDto);

    @Mapping(target = "userPosition.userPositionId", source = "userPositionId")
    @Mapping(target = "userDepartment.userDepartmentId", source = "userDepartmentId")
    @Mapping(target = "profileImage.fileManagerId", source = "profileImageId")
    UserAuth userAuthUpdateDtoToUserAuth(UserAuthUpdateDto userAuthUpdateDto);
}
