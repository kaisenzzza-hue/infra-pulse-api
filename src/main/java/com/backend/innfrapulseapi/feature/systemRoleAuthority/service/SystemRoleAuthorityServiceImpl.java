package com.backend.innfrapulseapi.feature.systemRoleAuthority.service;

import com.backend.innfrapulseapi.feature.systemRoleAuthority.model.SystemRoleAuthority;
import com.backend.innfrapulseapi.feature.systemRoleAuthority.repository.SystemRoleAuthorityRepository;
import com.backend.innfrapulseapi.base.Headers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SystemRoleAuthorityServiceImpl implements SystemRoleAuthorityService {

    private final SystemRoleAuthorityRepository systemRoleAuthorityRepository;

    @Override
    @Transactional
    public void saveAll(Headers headers, List<SystemRoleAuthority> systemRoleAuthorities, List<UUID> deletedSystemRoleAuthorityIds) {

        // DELETE RECORD
        if (deletedSystemRoleAuthorityIds != null && !deletedSystemRoleAuthorityIds.isEmpty()) {
            systemRoleAuthorityRepository.deleteBySystemRoleAuthorityIds(deletedSystemRoleAuthorityIds, headers.getOperatedBy().getUserAuthId(), headers.getOperatedAt());
        }

        if (!systemRoleAuthorities.isEmpty()){

            for (SystemRoleAuthority systemRoleAuthority : systemRoleAuthorities){

                SystemRoleAuthority data = null;

                if (systemRoleAuthority.getSystemRoleAuthorityId() == null){

                    data = new SystemRoleAuthority();
                    data.setCreatedBy(headers.getOperatedBy());
                    data.setCreatedAt(headers.getOperatedAt());

                }
                else {

                    data = systemRoleAuthorityRepository.findBySystemRoleAuthorityId(systemRoleAuthority.getSystemRoleAuthorityId());

                    if (data != null) {

                        data.setUpdatedBy(headers.getOperatedBy());
                        data.setUpdatedAt(headers.getOperatedAt());

                    }
                    else {

                        data = new SystemRoleAuthority();
                        data.setCreatedBy(headers.getOperatedBy());
                        data.setCreatedAt(headers.getOperatedAt());
                    }
                }

                data.setActiveAt(systemRoleAuthority.getActiveAt());
                data.setExpireAt(systemRoleAuthority.getExpireAt());

                data.setSystemRole(systemRoleAuthority.getSystemRole());
                data.setAppSystemAuthority(systemRoleAuthority.getAppSystemAuthority());

                data.setOperationStatus(1);
                data.setVisibleStatus(1);
                data.setEnableStatus(1);
                data.setDeletedStatus(0);

                systemRoleAuthorityRepository.save(data);
            }
        }

    }
}
