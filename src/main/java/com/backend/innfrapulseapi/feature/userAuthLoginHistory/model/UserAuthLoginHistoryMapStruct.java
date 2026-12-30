package com.backend.innfrapulseapi.feature.userAuthLoginHistory.model;

import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserAuthLoginHistoryMapStruct {

     UserAuthLoginHistory userAuthLoginHistoryCreateDtoToUserAuthLoginHistory(UserAuthLoginHistoryCreateDto createDto);

     UserAuthLoginHistory userAuthLoginHistoryUpdateDtoToUserAuthLoginHistory(UserAuthLoginHistoryUpdateDto updateDto);

}
