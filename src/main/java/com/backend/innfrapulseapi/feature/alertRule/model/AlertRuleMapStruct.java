package com.backend.innfrapulseapi.feature.alertRule.model;

import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface AlertRuleMapStruct {

    AlertRule createDtoToAlertRule(AlertRuleCreateDto createDto);

    AlertRule updateDtoToAlertRule(AlertRuleUpdateDto updateDto);
}
