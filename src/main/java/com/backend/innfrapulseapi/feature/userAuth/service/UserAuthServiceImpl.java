package com.backend.innfrapulseapi.feature.userAuth.service;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.Paginate;
import com.backend.innfrapulseapi.base.excel.Column;
import com.backend.innfrapulseapi.feature.userAuth.model.UserAuth;
import com.backend.innfrapulseapi.feature.userAuth.repository.UserAuthDao;
import com.backend.innfrapulseapi.feature.userAuth.repository.UserAuthRepository;
import com.backend.innfrapulseapi.feature.userAuthSystemRole.model.UserAuthSystemRole;
import com.backend.innfrapulseapi.feature.userAuthSystemRole.service.UserAuthSystemRoleService;
import com.backend.innfrapulseapi.feature.userAuthSystemRoleAuthorityExtend.model.UserAuthSystemRoleAuthorityExtend;
import com.backend.innfrapulseapi.feature.userAuthSystemRoleAuthorityExtend.service.UserAuthSystemRoleAuthorityExtendService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserAuthServiceImpl implements UserAuthService{

    private final UserAuthDao userAuthDao;
    private final UserAuthRepository userAuthRepository;

    private final UserAuthSystemRoleService userAuthSystemRoleService;
    private final UserAuthSystemRoleAuthorityExtendService userAuthSystemRoleAuthorityExtendService;

    @Override
    @Transactional
    public UUID save(Headers headers, UserAuth userAuth) {

        List<UserAuthSystemRole> userAuthSystemRoles = new ArrayList<>(userAuth.getUserAuthSystemRoles());
        List<UserAuthSystemRoleAuthorityExtend> userAuthSystemRoleAuthorityExtends = new ArrayList<>(userAuth.getUserAuthSystemRoleAuthorityExtends());

        userAuthRepository.save(userAuth);

        // USER AUTH SYSTEM ROLE
        for (UserAuthSystemRole userAuthSystemRole : userAuthSystemRoles){
            userAuthSystemRole.setUserAuth(userAuth);
        }

        userAuthSystemRoleService.saveAll(headers, userAuthSystemRoles, userAuth.getDeletedUserAuthSystemRoleIds());

        // USER AUTH SYSTEM ROLE AUTHORITY EXTEND
        for (UserAuthSystemRoleAuthorityExtend userAuthSystemRoleAuthorityExtend : userAuthSystemRoleAuthorityExtends){
            userAuthSystemRoleAuthorityExtend.setUserAuth(userAuth);
        }

        userAuthSystemRoleAuthorityExtendService.saveAll(headers, userAuthSystemRoleAuthorityExtends, userAuth.getDeletedUserAuthSystemRoleExtendIds());

        return userAuth.getUserAuthId();

    }

    @Override
    public Map<String, Object> getList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {

        int pageNum = (int) filter.get("pageNum");
        int pageSize = (int) filter.get("pageSize");

        int total = pageSize > 0 ? userAuthDao.countListing(headers, filter, fields, sorting) : 0;
        List<Map<String, Object>> branch = userAuthDao.getList(headers, filter, fields, sorting);
        return Paginate.starPage(pageNum, pageSize, (total > 0 ? total : branch.size()), branch);
    }

    @Override
    public Map<String, Object> getDetailByUserAuthId(Headers headers, UUID userAuthId) {

        return userAuthDao.getDetailByUserAuthId(headers, userAuthId);
    }

    @Override
    public Map<String, Object> getListingExport(Headers headers, Map<String, Object> filter, List<String> field, List<Map<String, String>> sorting, List<Column> columnData) {
        return null;
    }
}
