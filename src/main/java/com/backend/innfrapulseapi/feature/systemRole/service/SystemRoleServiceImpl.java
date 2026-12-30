package com.backend.innfrapulseapi.feature.systemRole.service;

import com.backend.innfrapulseapi.feature.systemRole.model.SystemRole;
import com.backend.innfrapulseapi.feature.systemRole.repository.SystemRoleDao;
import com.backend.innfrapulseapi.feature.systemRole.repository.SystemRoleRepository;
import com.backend.innfrapulseapi.feature.systemRoleAuthority.model.SystemRoleAuthority;
import com.backend.innfrapulseapi.feature.systemRoleAuthority.service.SystemRoleAuthorityService;
import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.Paginate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SystemRoleServiceImpl implements SystemRoleService {

    private final SystemRoleDao systemRoleDao;
    private final SystemRoleRepository systemRoleRepository;
    private final SystemRoleAuthorityService systemRoleAuthorityService;

    @Override
    public Map<String, Object> getSystemRoleList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {

        int pageNum = (int) filter.get("pageNum");
        int pageSize = (int) filter.get("pageSize");
        int total = pageSize > 0 ? systemRoleDao.countListing(headers, filter, fields, sorting) : 0;

        List<Map<String, Object>> systemRoles = systemRoleDao.getList(headers, filter, fields, sorting);

        return Paginate.starPage(pageNum, pageSize, (total > 0 ? total : systemRoles.size()), systemRoles);
    }

    @Override
    public Map<String, Object> getDetailBySystemRoleId(Headers headers, UUID systemRoleId) {

        return systemRoleDao.getDetailBySystemRoleId(headers, systemRoleId, true);

    }

    @Transactional
    @Override
    public UUID save(Headers headers, SystemRole systemRole) {

        // COMPANY SYSTEM ROLE
        List<SystemRoleAuthority> systemRoleAuthorities = new ArrayList<>(systemRole.getSystemRoleAuthorities());

        systemRoleRepository.save(systemRole);

        // COMPANY SYSTEM ROLE AUTHORITY
        for (SystemRoleAuthority systemRoleAuthority : systemRoleAuthorities) {
            systemRoleAuthority.setSystemRole(systemRole);
        }
        systemRoleAuthorityService.saveAll(headers, systemRoleAuthorities, systemRole.getDeletedSystemRoleAuthorityIds());

        return systemRole.getSystemRoleId();
    }
}