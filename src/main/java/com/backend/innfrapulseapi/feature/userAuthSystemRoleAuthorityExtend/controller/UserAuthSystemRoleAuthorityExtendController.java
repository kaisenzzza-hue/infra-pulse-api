package com.backend.innfrapulseapi.feature.userAuthSystemRoleAuthorityExtend.controller;

import com.backend.innfrapulseapi.feature.userAuthSystemRoleAuthorityExtend.model.*;
import com.backend.innfrapulseapi.feature.userAuthSystemRoleAuthorityExtend.service.UserAuthSystemRoleAuthorityExtendService;
import com.backend.innfrapulseapi.feature.userAuthSystemRoleAuthorityExtend.util.UserAuthSystemRoleAuthorityExtendUtil;
import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.PayloadApi;
import com.backend.innfrapulseapi.util.AppUtil;
import com.backend.innfrapulseapi.util.AuthorityUtil;
import com.backend.innfrapulseapi.util.HeaderUtil;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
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
public class UserAuthSystemRoleAuthorityExtendController {

    private final AppUtil appUtil;
    private final HeaderUtil headerUtil;
    private final MsgLocaleUtil msgLocaleUtil;
    private final AuthorityUtil authorityUtil;
    private final UserAuthSystemRoleAuthorityExtendService userAuthSystemRoleAuthorityExtendService;
    private final UserAuthSystemRoleAuthorityExtendUtil userAuthSystemRoleAuthorityExtendUtil;
    private final UserAuthSystemRoleAuthorityExtendMapStruct userAuthSystemRoleAuthorityExtendMapStruct;

    @PostMapping("/v1/user-auth-system-role-authority-extend/selection/list")
    public PayloadApi<?> getSelectionList(@RequestParam(required = false) Integer pageNum,
                                          @RequestParam(required = false) Integer pageSize,
                                          @RequestBody UserAuthSystemRoleAuthorityExtendFilterDto filterDto,
                                          HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);
        headers.setRequestFields(List.of(""));

        List<String> requestFields = headers.getRequestFields() != null ? new ArrayList<>(headers.getRequestFields()) : new ArrayList<>();
        List<Map<String, String>> sorts = filterDto != null && filterDto.sorting() != null ? new ArrayList<>(filterDto.sorting()) : new ArrayList<>();

        // CHECK AUTHORITY
        // authorityUtil.verify(headers, List.of(""), 1);

        // LOGICAL VALIDATION

        UserAuthSystemRoleAuthorityExtendFilterDto defaultFilter = UserAuthSystemRoleAuthorityExtendFilterDto
                .builder()
                .search(StringUtils.isNotBlank(filterDto.search()) ? ("*" + filterDto.search() + "*") : null)
                .activeStatus(filterDto.activeStatus())
                .enableStatus(filterDto.enableStatus())
                .requestFields(requestFields)
                .sorting(sorts)
                .build();

        // DATA GENERATE
        Map<String, Object> filter = userAuthSystemRoleAuthorityExtendUtil.generateListingFilter(headers, pageNum, pageSize, false, defaultFilter);
        List<String> fields = userAuthSystemRoleAuthorityExtendUtil.generateListingFields(headers, requestFields, sorts, 0);
        List<Map<String, String>> sorting = userAuthSystemRoleAuthorityExtendUtil.generateListingSorting(sorts);

        // DATA EXECUTE
        Map<String, Object> userAuthSystemRoleAuthorityExtend = userAuthSystemRoleAuthorityExtendService.getList(headers, filter, fields, sorting);

        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(userAuthSystemRoleAuthorityExtend)
                .build();

    }

    @PostMapping("/v1/user-auth-system-role-authority-extend/list")
    public PayloadApi<?> getList(@RequestParam(required = false) Integer pageNum,
                                       @RequestParam(required = false) Integer pageSize,
                                       @RequestBody UserAuthSystemRoleAuthorityExtendFilterDto filterDto,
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
        Map<String, Object> filter = userAuthSystemRoleAuthorityExtendUtil.generateListingFilter(headers, pageNum, pageSize, false, filterDto);
        List<String> fields = userAuthSystemRoleAuthorityExtendUtil.generateListingFields(headers, requestFields, sorts, 0);
        List<Map<String, String>> sorting = userAuthSystemRoleAuthorityExtendUtil.generateListingSorting(sorts);

        // DATA EXECUTE
        Map<String, Object> userAuthSystemRoleAuthorityExtend = userAuthSystemRoleAuthorityExtendService.getList(headers, filter, fields, sorting);

        // RESPONSE
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(userAuthSystemRoleAuthorityExtend)
                .build();

    }

    @PostMapping("/v1/user-auth-system-role-authority-extend/detail")
    public PayloadApi<?> getDetail(@RequestBody UserAuthSystemRoleAuthorityExtendDetailDto userAuthSystemRoleAuthorityExtendDetailDto,
                                HttpServletRequest request) {

        Headers headers = headerUtil.initHeader(request);

        // CHECK AUTHORITY
        // authorityUtil.verify(headers, List.of(""), 1);

        // LOGICAL VALIDATION

        // DATA EXECUTE
        Map<String, Object> userAuthSystemRoleAuthorityExtend = userAuthSystemRoleAuthorityExtendService.getDetailByUserAuthSystemRoleAuthorityExtendId(headers, userAuthSystemRoleAuthorityExtendDetailDto.userAuthSystemRoleAuthorityExtendId());

        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(userAuthSystemRoleAuthorityExtend)
                .build();

    }

    @PostMapping("/v1/user-auth-system-role-authority-extend/create")
    public PayloadApi<?> create(@RequestBody @Valid UserAuthSystemRoleAuthorityExtendCreateDto userAuthSystemRoleAuthorityExtendCreateDto,
                                HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);

        // CHECK AUTHORITY
        // authorityUtil.verify(headers, List.of("", ""), 1);

        // LOGICAL VALIDATION
        userAuthSystemRoleAuthorityExtendUtil.createValidation(headers, userAuthSystemRoleAuthorityExtendCreateDto);

        // DATA MAPPING
        UserAuthSystemRoleAuthorityExtend userAuthSystemRoleAuthorityExtend = userAuthSystemRoleAuthorityExtendUtil.userAuthSystemRoleAuthorityExtendCreateDtoToUserAuthSystemRoleAuthorityExtend(userAuthSystemRoleAuthorityExtendCreateDto);

        // DATA GENERATE
        UserAuthSystemRoleAuthorityExtend userAuthSystemRoleAuthorityExtendData = userAuthSystemRoleAuthorityExtendUtil.data(headers, userAuthSystemRoleAuthorityExtend, 0);

        // DATA EXECUTE
        UUID userAuthSystemRoleAuthorityExtendId = userAuthSystemRoleAuthorityExtendService.save(headers, userAuthSystemRoleAuthorityExtendData);

        Map<String, UUID> data = new LinkedHashMap<>();
        data.put("userAuthSystemRoleAuthorityExtendId", userAuthSystemRoleAuthorityExtendId);

        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(data)
                .build();

    }

    @PostMapping("/v1/user-auth-system-role-authority-extend/update")
    public PayloadApi<?> update(@RequestBody @Valid UserAuthSystemRoleAuthorityExtendUpdateDto userAuthSystemRoleAuthorityExtendUpdateDto,
                                HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);

        // CHECK AUTHORITY
        // authorityUtil.verify(headers, List.of("", ""), 1);

        // LOGICAL VALIDATION
        userAuthSystemRoleAuthorityExtendUtil.updateValidation(headers, userAuthSystemRoleAuthorityExtendUpdateDto);

        // DATA MAPPING
        UserAuthSystemRoleAuthorityExtend userAuthSystemRoleAuthorityExtend = userAuthSystemRoleAuthorityExtendUtil.userAuthSystemRoleAuthorityExtendUpdateDtoToUserAuthSystemRoleAuthorityExtend(userAuthSystemRoleAuthorityExtendUpdateDto);

        // DATA GENERATE
        UserAuthSystemRoleAuthorityExtend userAuthSystemRoleAuthorityExtendData = userAuthSystemRoleAuthorityExtendUtil.data(headers, userAuthSystemRoleAuthorityExtend, 1);

        // DATA EXECUTE
        UUID userAuthSystemRoleAuthorityExtendId = userAuthSystemRoleAuthorityExtendService.save(headers, userAuthSystemRoleAuthorityExtendData);

        Map<String, UUID> data = new LinkedHashMap<>();
        data.put("userAuthSystemRoleAuthorityExtendId", userAuthSystemRoleAuthorityExtendId);

        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(data)
                .build();

    }

}
