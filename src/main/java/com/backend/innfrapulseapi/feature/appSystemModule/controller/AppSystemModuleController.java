package com.backend.innfrapulseapi.feature.appSystemModule.controller;

import com.backend.innfrapulseapi.feature.appSystemModule.model.AppSystemModuleFilterDto;
import com.backend.innfrapulseapi.feature.appSystemModule.service.AppSystemModuleService;
import com.backend.innfrapulseapi.feature.appSystemModule.util.AppSystemModuleUtil;
import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.PayloadApi;
import com.backend.innfrapulseapi.util.HeaderUtil;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/rest")
public class AppSystemModuleController {

    private final HeaderUtil headerUtil;
    private final MsgLocaleUtil msgLocaleUtil;
    private final AppSystemModuleUtil appSystemModuleUtil;
    private final AppSystemModuleService appSystemModuleService;


    @PostMapping("/v1/app-system-module/selection/list")
    public PayloadApi<?> getSelectionList(@RequestParam(required = false) Integer pageNum,
                                                          @RequestParam(required = false) Integer pageSize,
                                                          @RequestBody AppSystemModuleFilterDto filterDto,
                                                          HttpServletRequest request) {

        // HEADERS
        Headers headers = headerUtil.initHeader(request);

        if (filterDto.showAuthorityStatus() != null && filterDto.showAuthorityStatus() == 1){
            headers.setRequestFields(List.of("companySystemAuthorities"));
        }
        else {
            headers.setRequestFields(List.of(""));
        }

        List<String> requestFields = headers.getRequestFields() != null ? new ArrayList<>(headers.getRequestFields()) : new ArrayList<>();
        List<Map<String, String>> sorts = filterDto != null && filterDto.sorting() != null ? new ArrayList<>(filterDto.sorting()) : new ArrayList<>();

        AppSystemModuleFilterDto defaultFilter = AppSystemModuleFilterDto.builder()
                .search(StringUtils.isNotBlank(filterDto.search()) ? ("*" + filterDto.search() + "*") : null)
                .excludeAppSystemModuleIds(filterDto.excludeAppSystemModuleIds())
                .activeStatus(filterDto.activeStatus())
                .enableStatus(filterDto.enableStatus())
                .sorting(sorts)
                .build();

        // DATA GENERATE
        Map<String, Object> filter = appSystemModuleUtil.generateListingFilter(headers, pageNum, pageSize, true, defaultFilter);
        List<String> fields = appSystemModuleUtil.generateListingFields(headers, requestFields, defaultFilter.sorting());
        List<Map<String, String>> sorting = appSystemModuleUtil.generateListingSorting(defaultFilter.sorting());

        // DATA_EXECUTE
        Map<String, Object> appSystemModules = appSystemModuleService.getAppSystemModuleList(headers, filter, fields, sorting);

        // DATA_RESPONSE
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "LISTING_INFORMATION"))
                .error(null)
                .payload(appSystemModules)
                .build();
    }
    @PostMapping("/v1/app-system-module/list")
    public PayloadApi<?> getList(@RequestParam(required = false) Integer pageNum,
                                                 @RequestParam(required = false) Integer pageSize,
                                                 @RequestBody AppSystemModuleFilterDto filterDto,
                                                 HttpServletRequest request) {

//      <<<<<< HEADERS >>>>>>
        Headers headers = headerUtil.initHeader(request);
        headers.setRequestFields(filterDto != null && filterDto.requestFields() != null ? filterDto.requestFields() : null);

        List<String> requestFields = filterDto != null && filterDto.requestFields() != null ? new ArrayList<>(filterDto.requestFields()) : new ArrayList<>();
        List<Map<String, String>> sorts = filterDto != null && filterDto.sorting() != null ? new ArrayList<>(filterDto.sorting()) : new ArrayList<>();

//      <<<<<< LOGICAL_VALIDATION >>>>>>

//      <<<<<< DATA GENERATE >>>>>>
        Map<String, Object> filter = appSystemModuleUtil.generateListingFilter(headers, pageNum, pageSize, false, filterDto);
        List<String> fields = appSystemModuleUtil.generateListingFields(headers, requestFields, sorts);
        List<Map<String, String>> sorting = appSystemModuleUtil.generateListingSorting(sorts);

//      <<<<<< DATA_EXECUTE >>>>>>
        Map<String, Object> appSystemModules = appSystemModuleService.getAppSystemModuleList(headers, filter, fields, sorting);

//      <<<<<< DATA_RESPONSE >>>>>>
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "LISTING_INFORMATION"))
                .error(null)
                .payload(appSystemModules)
                .build();
    }

}
