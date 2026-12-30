
package com.backend.innfrapulseapi.feature.userAuthSystemRoleAuthorityExtend.service;

import com.backend.innfrapulseapi.feature.userAuthSystemRoleAuthorityExtend.model.UserAuthSystemRoleAuthorityExtend;
import com.backend.innfrapulseapi.feature.userAuthSystemRoleAuthorityExtend.model.UserAuthSystemRoleAuthorityExtendMapStruct;
import com.backend.innfrapulseapi.feature.userAuthSystemRoleAuthorityExtend.repository.UserAuthSystemRoleAuthorityExtendDao;
import com.backend.innfrapulseapi.feature.userAuthSystemRoleAuthorityExtend.repository.UserAuthSystemRoleAuthorityExtendRepository;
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
public class UserAuthSystemRoleAuthorityExtendServiceImpl implements UserAuthSystemRoleAuthorityExtendService {

    private final AppUtil appUtil;
    private final AuthUtil authUtil;
    private final SqlUtil sqlUtil;
    private final MsgLocaleUtil msgLocaleUtil;
    private final UserAuthSystemRoleAuthorityExtendDao userAuthSystemRoleAuthorityExtendDao;
    private final UserAuthSystemRoleAuthorityExtendRepository userAuthSystemRoleAuthorityExtendRepository;
    private final UserAuthSystemRoleAuthorityExtendMapStruct userAuthSystemRoleAuthorityExtendMapStruct;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public Map<String, Object> getList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {

        int pageNum = (int) filter.get("pageNum");
        int pageSize = (int) filter.get("pageSize");

        int total = pageSize > 0 ? userAuthSystemRoleAuthorityExtendDao.countListing(headers, filter, fields, sorting) : 0;
        List<Map<String, Object>> userAuthSystemRoleAuthorityExtend = userAuthSystemRoleAuthorityExtendDao.getList(headers, filter, fields, sorting);
        return Paginate.starPage(pageNum, pageSize, (total > 0 ? total : userAuthSystemRoleAuthorityExtend.size()), userAuthSystemRoleAuthorityExtend);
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
    public Map<String, Object> getDetailByUserAuthSystemRoleAuthorityExtendId(Headers headers, UUID userAuthSystemRoleAuthorityExtendId) {
        return userAuthSystemRoleAuthorityExtendDao.getDetailByUserAuthSystemRoleAuthorityExtendId(headers, userAuthSystemRoleAuthorityExtendId);
    }

    @Override
    @Transactional
    public UUID save(Headers headers, UserAuthSystemRoleAuthorityExtend userAuthSystemRoleAuthorityExtend) {


        return null;

    }

    @Override
    @Transactional
    public void saveAll(Headers headers, List<UserAuthSystemRoleAuthorityExtend> userAuthSystemRoleAuthorityExtends, List<UUID> deletedUserAuthSystemRoleExtendIds) {

        // DELETE RECORD
        if (deletedUserAuthSystemRoleExtendIds != null && !deletedUserAuthSystemRoleExtendIds.isEmpty()) {
            userAuthSystemRoleAuthorityExtendRepository.deleteByUserAuthSystemRoleExtendIds(deletedUserAuthSystemRoleExtendIds, headers.getOperatedBy().getUserAuthId(), headers.getOperatedAt());
        }

        if (!userAuthSystemRoleAuthorityExtends.isEmpty()){

            for (UserAuthSystemRoleAuthorityExtend userAuthSystemRoleAuthorityExtend : userAuthSystemRoleAuthorityExtends){

                UserAuthSystemRoleAuthorityExtend data = null;

                if (userAuthSystemRoleAuthorityExtend.getUserAuthSystemRoleExtendId() == null){

                    data = new UserAuthSystemRoleAuthorityExtend();
                    data.setCreatedBy(headers.getOperatedBy());
                    data.setCreatedAt(headers.getOperatedAt());

                }
                else {

                    data = userAuthSystemRoleAuthorityExtendRepository.findByUserAuthSystemRoleExtendId(userAuthSystemRoleAuthorityExtend.getUserAuthSystemRoleExtendId());

                    if (data != null) {

                        data.setUpdatedBy(headers.getOperatedBy());
                        data.setUpdatedAt(headers.getOperatedAt());

                    }
                    else {

                        data = new UserAuthSystemRoleAuthorityExtend();
                        data.setCreatedBy(headers.getOperatedBy());
                        data.setCreatedAt(headers.getOperatedAt());
                    }
                }

                data.setActiveAt(userAuthSystemRoleAuthorityExtend.getActiveAt());
                data.setExpireAt(userAuthSystemRoleAuthorityExtend.getExpireAt());

                data.setUserAuth(userAuthSystemRoleAuthorityExtend.getUserAuth());
                data.setAppSystemAuthority(userAuthSystemRoleAuthorityExtend.getAppSystemAuthority());

                data.setOperationStatus(1);
                data.setVisibleStatus(1);
                data.setEnableStatus(1);
                data.setDeletedStatus(0);

                userAuthSystemRoleAuthorityExtendRepository.save(data);
            }
        }
    }
}

