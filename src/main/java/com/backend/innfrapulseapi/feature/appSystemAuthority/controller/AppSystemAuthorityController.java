package com.backend.innfrapulseapi.feature.appSystemAuthority.controller;

import com.backend.innfrapulseapi.feature.appSystemAuthority.model.AppSystemAuthority;
import com.backend.innfrapulseapi.feature.appSystemAuthority.model.AppSystemAuthorityDetailFilter;
import com.backend.innfrapulseapi.feature.appSystemAuthority.model.AppSystemAuthorityFilterDto;
import com.backend.innfrapulseapi.feature.appSystemAuthority.model.AppSystemAuthorityUpdateDto;
import com.backend.innfrapulseapi.feature.appSystemAuthority.service.AppSystemAuthorityService;
import com.backend.innfrapulseapi.feature.appSystemAuthority.util.AppSystemAuthorityUtil;
import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.PayloadApi;
import com.backend.innfrapulseapi.feature.systemAuthority.model.SaveTitleDto;
import com.backend.innfrapulseapi.feature.systemAuthority.model.TitleFilterDto;
import com.backend.innfrapulseapi.util.AuthorityUtil;
import com.backend.innfrapulseapi.util.HeaderUtil;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
import com.backend.innfrapulseapi.feature.systemAuthority.util.TitleUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/rest")
public class AppSystemAuthorityController {

    private final HeaderUtil headerUtil;
    private final MsgLocaleUtil msgLocaleUtil;
    private final AuthorityUtil authorityUtil;
    private final AppSystemAuthorityUtil appSystemAuthorityUtil;
    private final AppSystemAuthorityService appSystemAuthorityService;
    private final TitleUtil titleUtil;

    @PostMapping("/v1/app-system-authority/selection/list")
    public PayloadApi<?> getSelectionList(@RequestParam(required = false) Integer pageNum,
                                          @RequestParam(required = false) Integer pageSize,
                                          @RequestBody AppSystemAuthorityFilterDto filterDto,
                                          HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);
        headers.setRequestFields(List.of(""));

        List<String> requestFields = headers.getRequestFields() != null ? new ArrayList<>(headers.getRequestFields()) : new ArrayList<>();
        List<Map<String, String>> sorts = filterDto != null && filterDto.sorting() != null ? new ArrayList<>(filterDto.sorting()) : new ArrayList<>();

        // CHECK AUTHORITY
        // authorityUtil.verify(headers, "");

        // LOGICAL VALIDATION

        AppSystemAuthorityFilterDto defaultFilter = AppSystemAuthorityFilterDto.builder()
                .search(StringUtils.isNotBlank(filterDto.search()) ? ("*" + filterDto.search() + "*") : null)
                .excludeAppSystemAuthorityIds(filterDto.excludeAppSystemAuthorityIds())
                .activeStatus(filterDto.activeStatus())
                .enableStatus(filterDto.enableStatus())
                .requestFields(requestFields)
                .sorting(sorts)
                .build();

        // DATA GENERATE
        Map<String, Object> filter = appSystemAuthorityUtil.generateListingFilter(headers, pageNum, pageSize, true, defaultFilter);
        List<String> fields = appSystemAuthorityUtil.generateListingFields(headers, requestFields, sorts, 0);
        List<Map<String, String>> sorting = appSystemAuthorityUtil.generateListingSorting(sorts);

        // DATA EXECUTE
        Map<String, Object> employeeAuth = appSystemAuthorityService.getList(headers, filter, fields, sorting);

        // RESPONSE
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(employeeAuth)
                .build();
    }

    @PostMapping("/v1/app-system-authority/list")
    public PayloadApi<?> getList(@RequestParam(required = false) Integer pageNum,
                                 @RequestParam(required = false) Integer pageSize,
                                 @RequestBody AppSystemAuthorityFilterDto filterDto,
                                 HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);
        headers.setRequestFields(filterDto != null && filterDto.requestFields() != null ? filterDto.requestFields() : null);

        List<String> requestFields = filterDto != null && filterDto.requestFields() != null ? new ArrayList<>(filterDto.requestFields()) : new ArrayList<>();
        List<Map<String, String>> sorts = filterDto != null && filterDto.sorting() != null ? new ArrayList<>(filterDto.sorting()) : new ArrayList<>();

        // CHECK AUTHORITY
        authorityUtil.verify(headers, List.of("LSTCSA"), 1);

        // LOGICAL VALIDATION

        // DATA GENERATE
        Map<String, Object> filter = appSystemAuthorityUtil.generateListingFilter(headers, pageNum, pageSize, false, filterDto);
        List<String> fields = appSystemAuthorityUtil.generateListingFields(headers, requestFields, sorts, 0);
        List<Map<String, String>> sorting = appSystemAuthorityUtil.generateListingSorting(sorts);

        // DATA EXECUTE
        Map<String, Object> employeeAuth = appSystemAuthorityService.getList(headers, filter, fields, sorting);

        // RESPONSE
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(employeeAuth)
                .build();
    }

    @PostMapping("/v1/app-system-authority/detail")
    public PayloadApi<?> getDetail(@RequestBody @Valid AppSystemAuthorityDetailFilter filterDto,
                                   HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);

        // CHECK AUTHORITY
        authorityUtil.verify(headers, List.of("VIWCSA", "DTLCSA"), 1);

        // LOGICAL VALIDATION

        // DATA GENERATE

        // DATA EXECUTE
        Map<String, Object> branch = appSystemAuthorityService.getDetailByAppSystemAuthorityId(headers, filterDto.appSystemAuthorityId());

        // DATA RESPONSE
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(branch)
                .build();
    }

    @PostMapping("/v1/app-system-authority/update")
    public PayloadApi<?> update(@RequestBody @Valid AppSystemAuthorityUpdateDto updateDto,
                                HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);

        // CHECK AUTHORITY
        authorityUtil.verify(headers, List.of("SAVCSA", "CRTCSA"), 1);

        // LOGICAL VALIDATION
        appSystemAuthorityUtil.updateValidation(headers, updateDto);

        // DATA MAPPING
        AppSystemAuthority appSystemAuthority = appSystemAuthorityUtil.appSystemAuthorityUpdateDtoToAppSystemAuthority(updateDto);

        // DATA GENERATE
        AppSystemAuthority appSystemAuthorityData = appSystemAuthorityUtil.data(headers, appSystemAuthority, 1);

        // DATA EXECUTE
        UUID appSystemAuthorityId = appSystemAuthorityService.save(headers, appSystemAuthorityData);

        Map<String, UUID> data = new LinkedHashMap<>();
        data.put("appSystemAuthorityId", appSystemAuthorityId);

        // DATA RESPONSE
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(data)
                .build();

    }

    @PostMapping("/v1/app-system-authority/app-system-authority-title/list")
    public PayloadApi<?> getAppSystemAuthorityTitleList(@RequestBody @Valid TitleFilterDto filterDto,
                                               HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);

        List<Map<String, Object>> data = titleUtil.getList(headers, "company_system_authority_title", "company_system_authority_id", filterDto.parentId(), "authority_title");

        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(data)
                .build();

    }

    @PostMapping("/v1/app-system-authority/app-system-authority-title/save")
    public PayloadApi<?> saveAppSystemAuthorityTitle(@RequestBody @Valid SaveTitleDto saveDto,
                                            HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);

        titleUtil.save(headers, "company_system_authority_title", "company_system_authority_id", "authority_title", saveDto);

        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(null)
                .build();

    }

}
