package com.backend.innfrapulseapi.feature.auth.model;

public record RequestAuthorityDto(String sysCode,
                                  String roleCode,
                                  Boolean onlyExtend,
                                  Boolean requiredMenu,
                                  String platformCode) {
}
