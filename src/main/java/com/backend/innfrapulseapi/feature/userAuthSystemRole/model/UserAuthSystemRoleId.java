package com.backend.innfrapulseapi.feature.userAuthSystemRole.model;

import com.backend.innfrapulseapi.feature.systemRole.model.SystemRole;
import com.backend.innfrapulseapi.feature.userAuth.model.UserAuth;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

@Setter
@Getter
@NoArgsConstructor
public class UserAuthSystemRoleId implements Serializable {
    private UserAuth userAuth;
    private SystemRole systemRole;
}
