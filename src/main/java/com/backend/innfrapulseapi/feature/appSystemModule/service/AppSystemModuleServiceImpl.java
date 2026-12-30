package com.backend.innfrapulseapi.feature.appSystemModule.service;

import com.backend.innfrapulseapi.feature.appSystemModule.repository.AppSystemModuleDao;
import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.Paginate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AppSystemModuleServiceImpl implements AppSystemModuleService {

    private final AppSystemModuleDao appSystemModuleDao;

//    <<<<<< COMPANY_SYSTEM_ROLE_LIST >>>>>>
    @Override
    public Map<String, Object> getAppSystemModuleList(Headers headers, Map<String, Object> filter, List<String> fields, List<Map<String, String>> sorting) {

        int pageNum = (int) filter.get("pageNum");
        int pageSize = (int) filter.get("pageSize");

        int total = pageSize > 0 ? appSystemModuleDao.countListing(headers, filter, fields, sorting) : 0;
        List<Map<String, Object>> appSystemModules = appSystemModuleDao.listing(headers, filter, fields, sorting);

        return Paginate.starPage(pageNum, pageSize, (total > 0 ? total : appSystemModules.size()), appSystemModules);
    }
}
