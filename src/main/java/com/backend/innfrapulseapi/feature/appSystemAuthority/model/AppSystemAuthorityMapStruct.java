package com.backend.innfrapulseapi.feature.appSystemAuthority.model;

import com.backend.innfrapulseapi.feature.appSystemAuthorityPlatform.model.AppSystemAuthorityPlatformMapStruct;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE, uses = {AppSystemAuthorityPlatformMapStruct.class})
public interface AppSystemAuthorityMapStruct {
    AppSystemAuthority appSystemAuthorityCreateDtoToAppSystemAuthority(AppSystemAuthorityCreateDto createDto);
    AppSystemAuthority appSystemAuthorityUpdateDtoToAppSystemAuthority(AppSystemAuthorityUpdateDto updateDto);
}
