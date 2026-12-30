package com.backend.innfrapulseapi.feature.systemRoleAuthority.model;

import com.backend.innfrapulseapi.feature.appSystemAuthority.model.AppSystemAuthority;
import com.backend.innfrapulseapi.feature.systemRole.model.SystemRole;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
@NoArgsConstructor
public class SystemRoleAuthorityId implements Serializable {
    private SystemRole systemRole;
    private AppSystemAuthority appSystemAuthority;
}
