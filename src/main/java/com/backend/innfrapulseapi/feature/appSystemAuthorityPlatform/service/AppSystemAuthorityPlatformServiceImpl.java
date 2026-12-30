
package com.backend.innfrapulseapi.feature.appSystemAuthorityPlatform.service;

import com.backend.innfrapulseapi.feature.appSystemAuthorityPlatform.model.AppSystemAuthorityPlatform;
import com.backend.innfrapulseapi.feature.appSystemAuthorityPlatform.model.AppSystemAuthorityPlatformMapStruct;
import com.backend.innfrapulseapi.feature.appSystemAuthorityPlatform.repository.AppSystemAuthorityPlatformDao;
import com.backend.innfrapulseapi.feature.appSystemAuthorityPlatform.repository.AppSystemAuthorityPlatformRepository;
import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.Paginate;
import com.backend.innfrapulseapi.base.excel.Column;
import com.backend.innfrapulseapi.util.AppUtil;
import com.backend.innfrapulseapi.util.AuthUtil;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
import com.backend.innfrapulseapi.util.SqlUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class AppSystemAuthorityPlatformServiceImpl implements AppSystemAuthorityPlatformService {

    private final AppUtil appUtil;
    private final AuthUtil authUtil;
    private final SqlUtil sqlUtil;
    private final MsgLocaleUtil msgLocaleUtil;
    private final AppSystemAuthorityPlatformDao appSystemAuthorityPlatformDao;
    private final AppSystemAuthorityPlatformRepository appSystemAuthorityPlatformRepository;
    private final AppSystemAuthorityPlatformMapStruct appSystemAuthorityPlatformMapStruct;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public Map<String, Object> getList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {

        int pageNum = (int) filter.get("pageNum");
        int pageSize = (int) filter.get("pageSize");

        int total = pageSize > 0 ? appSystemAuthorityPlatformDao.countListing(headers, filter, fields, sorting) : 0;
        List<Map<String, Object>> appSystemAuthorityPlatform = appSystemAuthorityPlatformDao.getList(headers, filter, fields, sorting);
        return Paginate.starPage(pageNum, pageSize, (total > 0 ? total : appSystemAuthorityPlatform.size()), appSystemAuthorityPlatform);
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

    @Override
    public Map<String, Object> getDetailByAppSystemAuthorityPlatformId(Headers headers, UUID appSystemAuthorityPlatformId) {
        return appSystemAuthorityPlatformDao.getDetailByAppSystemAuthorityPlatformId(headers, appSystemAuthorityPlatformId);
    }

    @Override
    @Transactional
    public void saveAll(Headers headers, List<AppSystemAuthorityPlatform> appSystemAuthorityPlatforms, List<UUID> deletedAppSystemAuthorityPlatformIds) {

        // DELETE RECORD
        if (deletedAppSystemAuthorityPlatformIds != null && !deletedAppSystemAuthorityPlatformIds.isEmpty()) {
            appSystemAuthorityPlatformRepository.deleteByAppSystemAuthorityPlatformIds(deletedAppSystemAuthorityPlatformIds, headers.getOperatedBy().getUserAuthId(), headers.getOperatedAt());
        }

        if (!appSystemAuthorityPlatforms.isEmpty()){

            for (AppSystemAuthorityPlatform appSystemAuthorityPlatform : appSystemAuthorityPlatforms){

                AppSystemAuthorityPlatform data = null;

                if (appSystemAuthorityPlatform.getAppSystemAuthorityPlatformId() == null){

                    data = new AppSystemAuthorityPlatform();
                    data.setCreatedBy(headers.getOperatedBy());
                    data.setCreatedAt(headers.getOperatedAt());

                }
                else {

                    data = appSystemAuthorityPlatformRepository.findByAppSystemAuthorityPlatformId(appSystemAuthorityPlatform.getAppSystemAuthorityPlatformId());

                    if (data != null) {

                        data.setUpdatedBy(headers.getOperatedBy());
                        data.setUpdatedAt(headers.getOperatedAt());

                    }
                    else {

                        data = new AppSystemAuthorityPlatform();
                        data.setCreatedBy(headers.getOperatedBy());
                        data.setCreatedAt(headers.getOperatedAt());

                    }

                }

                data.setAppSystemAuthority(appSystemAuthorityPlatform.getAppSystemAuthority());
                data.setAuthorityPlatformCode(appSystemAuthorityPlatform.getAuthorityPlatformCode());
                data.setIcon(appSystemAuthorityPlatform.getIcon());
                data.setIconUrl(appSystemAuthorityPlatform.getIconUrl());
                data.setImage(appSystemAuthorityPlatform.getImage());
                data.setImageUrl(appSystemAuthorityPlatform.getImageUrl());
                data.setTitle(appSystemAuthorityPlatform.getTitle());
                data.setSubtitle(appSystemAuthorityPlatform.getSubtitle());
                data.setFunctionCode(appSystemAuthorityPlatform.getFunctionCode());
                data.setFunctionData(appSystemAuthorityPlatform.getFunctionData());

                data.setActiveAt(appSystemAuthorityPlatform.getActiveAt());
                data.setExpireAt(appSystemAuthorityPlatform.getExpireAt());

                data.setOperationStatus(1);
                data.setVisibleStatus(1);
                data.setEnableStatus(appSystemAuthorityPlatform.getEnableStatus());
                data.setDeletedStatus(0);

                appSystemAuthorityPlatformRepository.save(data);

            }
        }
    }

    @Override
    @Transactional
    public UUID save(Headers headers, AppSystemAuthorityPlatform appSystemAuthorityPlatform) {


        return null;

    }

}

