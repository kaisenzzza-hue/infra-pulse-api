package com.backend.innfrapulseapi.feature.appSystemAuthority.service;

import com.backend.innfrapulseapi.feature.appSystemAuthority.model.AppSystemAuthority;
import com.backend.innfrapulseapi.feature.appSystemAuthority.repository.AppSystemAuthorityDao;
import com.backend.innfrapulseapi.feature.appSystemAuthority.repository.AppSystemAuthorityRepository;
import com.backend.innfrapulseapi.feature.appSystemAuthorityPlatform.model.AppSystemAuthorityPlatform;
import com.backend.innfrapulseapi.feature.appSystemAuthorityPlatform.service.AppSystemAuthorityPlatformService;
import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.Paginate;
import com.backend.innfrapulseapi.base.excel.Column;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class AppSystemAuthorityServiceImpl implements AppSystemAuthorityService {

    private final AppSystemAuthorityDao appSystemAuthorityDao;
    private final AppSystemAuthorityRepository appSystemAuthorityRepository;
    private final AppSystemAuthorityPlatformService appSystemAuthorityPlatformService;


    @Override
    public List<Map<String, Object>> getAppSystemAuthoritySelectionBySystemRoleId(Headers headers, UUID authId, String sysCode, List<String> authorityCodes, String roleCode, Boolean onlyExtend, Boolean requiredMenu, String platformCode, Boolean isCheckedExist) {
        return appSystemAuthorityDao.getCompanySystemAuthorities(headers, authId, sysCode, authorityCodes, roleCode, onlyExtend, requiredMenu, platformCode, isCheckedExist);
    }

    @Override
    @Transactional
    public UUID save(Headers headers, AppSystemAuthority appSystemAuthority) {

        // COMPANY SYSTEM AUTHORITY
        List<AppSystemAuthorityPlatform> appSystemAuthorityPlatforms = new ArrayList<>(appSystemAuthority.getAppSystemAuthorityPlatforms());

        appSystemAuthorityRepository.save(appSystemAuthority);

        // COMPANY SYSTEM AUTHORITY PLATFORM
        for (AppSystemAuthorityPlatform appSystemAuthorityPlatform : appSystemAuthorityPlatforms) {
            appSystemAuthorityPlatform.setAppSystemAuthority(appSystemAuthority);
        }
        appSystemAuthorityPlatformService.saveAll(headers, appSystemAuthorityPlatforms, appSystemAuthority.getDeletedAppSystemAuthorityPlatformIds());

        return appSystemAuthority.getAppSystemAuthorityId();
    }

    @Override
    public Map<String, Object> getList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {

        int pageNum = (int) filter.get("pageNum");
        int pageSize = (int) filter.get("pageSize");

        int total = pageSize > 0 ? appSystemAuthorityDao.countListing(headers, filter, fields, sorting) : 0;
        List<Map<String, Object>> companySystemAuthorities = appSystemAuthorityDao.getList(headers, filter, fields, sorting);
        return Paginate.starPage(pageNum, pageSize, (total > 0 ? total : companySystemAuthorities.size()), companySystemAuthorities);
    }

    @Override
    public Map<String, Object> getDetailByAppSystemAuthorityId(Headers headers, UUID appSystemAuthorityId) {
        return appSystemAuthorityDao.getDetailByAppSystemAuthorityId(headers, appSystemAuthorityId);
    }

    @Override
    public Map<String, Object> getListExport(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting, List<Column> columnData){

        // Match Data & Columns
        List<Map<String, Object>> rowData = new ArrayList<>();

        Map<String, Object> exportData = new LinkedHashMap<>();
        exportData.put("columnData", columnData);
        exportData.put("rowData", rowData);

        return exportData;
    }

}
