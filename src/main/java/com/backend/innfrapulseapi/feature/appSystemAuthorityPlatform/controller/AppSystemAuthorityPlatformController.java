package com.backend.innfrapulseapi.feature.appSystemAuthorityPlatform.controller;

import com.backend.innfrapulseapi.feature.appSystemAuthorityPlatform.model.*;
import com.backend.innfrapulseapi.feature.appSystemAuthorityPlatform.service.AppSystemAuthorityPlatformService;
import com.backend.innfrapulseapi.feature.appSystemAuthorityPlatform.util.AppSystemAuthorityPlatformUtil;
import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.PayloadApi;
import com.backend.innfrapulseapi.feature.systemAuthority.model.SaveTitleDto;
import com.backend.innfrapulseapi.feature.systemAuthority.model.TitleFilterDto;
import com.backend.innfrapulseapi.util.*;
import com.backend.innfrapulseapi.feature.systemAuthority.util.TitleUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/rest")
@Slf4j
public class AppSystemAuthorityPlatformController {

    private final AppUtil appUtil;
    private final HeaderUtil headerUtil;
    private final MsgLocaleUtil msgLocaleUtil;
    private final AuthorityUtil authorityUtil;
    private final AppSystemAuthorityPlatformService appSystemAuthorityPlatformService;
    private final AppSystemAuthorityPlatformUtil appSystemAuthorityPlatformUtil;
    private final TitleUtil titleUtil;

    @PostMapping("/v1/app-system-authority-platform/selection/list")
    public PayloadApi<?> getSelectionList(@RequestParam(required = false) Integer pageNum,
                                          @RequestParam(required = false) Integer pageSize,
                                          @RequestBody AppSystemAuthorityPlatformFilterDto filterDto,
                                          HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);
        headers.setRequestFields(List.of(""));

        List<String> requestFields = headers.getRequestFields() != null ? new ArrayList<>(headers.getRequestFields()) : new ArrayList<>();
        List<Map<String, String>> sorts = filterDto != null && filterDto.sorting() != null ? new ArrayList<>(filterDto.sorting()) : new ArrayList<>();

        // CHECK AUTHORITY
        // authorityUtil.verify(headers, List.of(""), 1);

        // LOGICAL VALIDATION

        AppSystemAuthorityPlatformFilterDto defaultFilter = AppSystemAuthorityPlatformFilterDto
                .builder()
                .search(StringUtils.isNotBlank(filterDto.search()) ? ("*" + filterDto.search() + "*") : null)
                .activeStatus(filterDto.activeStatus())
                .enableStatus(filterDto.enableStatus())
                .requestFields(requestFields)
                .sorting(sorts)
                .build();

        // DATA GENERATE
        Map<String, Object> filter = appSystemAuthorityPlatformUtil.generateListingFilter(headers, pageNum, pageSize, false, defaultFilter);
        List<String> fields = appSystemAuthorityPlatformUtil.generateListingFields(headers, requestFields, sorts, 0);
        List<Map<String, String>> sorting = appSystemAuthorityPlatformUtil.generateListingSorting(sorts);

        // DATA EXECUTE
        Map<String, Object> appSystemAuthorityPlatform = appSystemAuthorityPlatformService.getList(headers, filter, fields, sorting);

        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(appSystemAuthorityPlatform)
                .build();

    }

    @PostMapping("/v1/app-system-authority-platform/list")
    public PayloadApi<?> getList(@RequestParam(required = false) Integer pageNum,
                                       @RequestParam(required = false) Integer pageSize,
                                       @RequestBody AppSystemAuthorityPlatformFilterDto filterDto,
                                       HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);
        headers.setRequestFields(filterDto != null && filterDto.requestFields() != null ? filterDto.requestFields() : null);

        List<String> requestFields = filterDto != null && filterDto.requestFields() != null ? new ArrayList<>(filterDto.requestFields()) : new ArrayList<>();
        List<Map<String, String>> sorts = filterDto != null && filterDto.sorting() != null ? new ArrayList<>(filterDto.sorting()) : new ArrayList<>();

        // CHECK AUTHORITY
        // authorityUtil.verify(headers, List.of(""), 1);

        // LOGICAL VALIDATION

        // DATA GENERATE
        Map<String, Object> filter = appSystemAuthorityPlatformUtil.generateListingFilter(headers, pageNum, pageSize, false, filterDto);
        List<String> fields = appSystemAuthorityPlatformUtil.generateListingFields(headers, requestFields, sorts, 0);
        List<Map<String, String>> sorting = appSystemAuthorityPlatformUtil.generateListingSorting(sorts);

        // DATA EXECUTE
        Map<String, Object> appSystemAuthorityPlatform = appSystemAuthorityPlatformService.getList(headers, filter, fields, sorting);

        // RESPONSE
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(appSystemAuthorityPlatform)
                .build();

    }

    @PostMapping("/v1/app-system-authority-platform/detail")
    public PayloadApi<?> getDetail(@RequestBody AppSystemAuthorityPlatformDetailDto appSystemAuthorityPlatformDetailDto,
                                HttpServletRequest request) {

        Headers headers = headerUtil.initHeader(request);

        // CHECK AUTHORITY
        // authorityUtil.verify(headers, List.of(""), 1);

        // LOGICAL VALIDATION

        // DATA EXECUTE
        Map<String, Object> appSystemAuthorityPlatform = appSystemAuthorityPlatformService.getDetailByAppSystemAuthorityPlatformId(headers, appSystemAuthorityPlatformDetailDto.appSystemAuthorityPlatformId());

        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(appSystemAuthorityPlatform)
                .build();

    }

    @PostMapping("/v1/app-system-authority-platform/create")
    public PayloadApi<?> create(@RequestBody @Valid AppSystemAuthorityPlatformCreateDto appSystemAuthorityPlatformCreateDto,
                                HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);

        // CHECK AUTHORITY
        // authorityUtil.verify(headers, List.of("", ""), 1);

        // LOGICAL VALIDATION
        appSystemAuthorityPlatformUtil.createValidation(headers, appSystemAuthorityPlatformCreateDto);

        // DATA MAPPING
        AppSystemAuthorityPlatform appSystemAuthorityPlatform = appSystemAuthorityPlatformUtil.appSystemAuthorityPlatformCreateDtoToAppSystemAuthorityPlatform(appSystemAuthorityPlatformCreateDto);

        // DATA GENERATE
        AppSystemAuthorityPlatform appSystemAuthorityPlatformData = appSystemAuthorityPlatformUtil.data(headers, appSystemAuthorityPlatform, 0);

        // DATA EXECUTE
        UUID appSystemAuthorityPlatformId = appSystemAuthorityPlatformService.save(headers, appSystemAuthorityPlatformData);

        Map<String, UUID> data = new LinkedHashMap<>();
        data.put("appSystemAuthorityPlatformId", appSystemAuthorityPlatformId);

        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(data)
                .build();

    }

    @PostMapping("/v1/app-system-authority-platform/update")
    public PayloadApi<?> update(@RequestBody @Valid AppSystemAuthorityPlatformUpdateDto appSystemAuthorityPlatformUpdateDto,
                                HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);

        // CHECK AUTHORITY
        // authorityUtil.verify(headers, List.of("", ""), 1);

        // LOGICAL VALIDATION
        appSystemAuthorityPlatformUtil.updateValidation(headers, appSystemAuthorityPlatformUpdateDto);

        // DATA MAPPING
        AppSystemAuthorityPlatform appSystemAuthorityPlatform = appSystemAuthorityPlatformUtil.appSystemAuthorityPlatformUpdateDtoToAppSystemAuthorityPlatform(appSystemAuthorityPlatformUpdateDto);

        // DATA GENERATE
        AppSystemAuthorityPlatform appSystemAuthorityPlatformData = appSystemAuthorityPlatformUtil.data(headers, appSystemAuthorityPlatform, 1);

        // DATA EXECUTE
        UUID appSystemAuthorityPlatformId = appSystemAuthorityPlatformService.save(headers, appSystemAuthorityPlatformData);

        Map<String, UUID> data = new LinkedHashMap<>();
        data.put("appSystemAuthorityPlatformId", appSystemAuthorityPlatformId);

        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(data)
                .build();

    }

    @PostMapping("/v1/app-system-authority-platform/app-system-authority-platform-title/list")
    public PayloadApi<?> getAppSystemAuthorityPlatformTitleList(@RequestBody @Valid TitleFilterDto filterDto,
                                                            HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);

        List<Map<String, Object>> data = titleUtil.getList(headers, "company_system_authority_platform_title", "company_system_authority_platform_id", filterDto.parentId(), "title");

        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(data)
                .build();

    }

    @PostMapping("/v1/app-system-authority-platform/app-system-authority-platform-title/save")
    public PayloadApi<?> saveAppSystemAuthorityPlatformTitle(@RequestBody @Valid SaveTitleDto saveDto,
                                                         HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);

        titleUtil.save(headers, "company_system_authority_platform_title", "company_system_authority_platform_id", "title", saveDto);

        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(null)
                .build();

    }

    @PostMapping("/v1/app-system-authority-platform/app-system-authority-platform-subtitle/list")
    public PayloadApi<?> getAppSystemAuthorityPlatformSubtitleList(@RequestBody @Valid TitleFilterDto filterDto,
                                                                    HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);

        List<Map<String, Object>> data = titleUtil.getList(headers, "company_system_authority_platform_subtitle", "company_system_authority_platform_id", filterDto.parentId(), "subtitle");

        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(data)
                .build();

    }

    @PostMapping("/v1/app-system-authority-platform/app-system-authority-platform-subtitle/save")
    public PayloadApi<?> saveAppSystemAuthorityPlatformSubtitle(@RequestBody @Valid SaveTitleDto saveDto,
                                                                 HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);

        titleUtil.save(headers, "company_system_authority_platform_subtitle", "company_system_authority_platform_id", "subtitle", saveDto);

        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(null)
                .build();

    }

}
