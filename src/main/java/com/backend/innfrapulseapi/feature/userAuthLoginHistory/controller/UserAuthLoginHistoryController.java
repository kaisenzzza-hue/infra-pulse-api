package com.backend.innfrapulseapi.feature.userAuthLoginHistory.controller;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.PayloadApi;
import com.backend.innfrapulseapi.feature.userAuthLoginHistory.model.*;
import com.backend.innfrapulseapi.feature.userAuthLoginHistory.service.UserAuthLoginHistoryService;
import com.backend.innfrapulseapi.feature.userAuthLoginHistory.util.UserAuthLoginHistoryUtil;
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

/**
 * Ported from monolith app/userAuthLoginHistory/controller/UserAuthLoginHistoryController.java.
 *
 * The Excel/PDF export helpers (ExportFileUtil / PDFGeneratorUtil), the mail and telegram
 * services and the local export directory are not ported, so the related dependencies are
 * dropped.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/rest")
@Slf4j
public class UserAuthLoginHistoryController {

    private final AppUtil appUtil;
    private final HeaderUtil headerUtil;
    private final MsgLocaleUtil msgLocaleUtil;
    private final AuthorityUtil authorityUtil;
    private final UserAuthLoginHistoryService userAuthLoginHistoryService;
    private final UserAuthLoginHistoryUtil userAuthLoginHistoryUtil;
    private final UserAuthLoginHistoryMapStruct userAuthLoginHistoryMapStruct;

    @PostMapping("/v1/user-auth-login-history/selection/list")
    public PayloadApi<?> getSelectionList(@RequestParam(required = false) Integer pageNum,
                                              @RequestParam(required = false) Integer pageSize,
                                              @RequestBody UserAuthLoginHistoryFilterDto filterDto,
                                              HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);

        headers.setRequestFields(List.of(""));

        List<String> requestFields = headers.getRequestFields() != null ? new ArrayList<>(headers.getRequestFields()) : new ArrayList<>();
        List<Map<String, String>> sorts = filterDto != null && filterDto.sorting() != null ? new ArrayList<>(filterDto.sorting()) : new ArrayList<>();

        // CHECK AUTHORITY
        // authorityUtil.verify(headers, List.of(""), 1);

        // LOGICAL VALIDATION

        UserAuthLoginHistoryFilterDto defaultFilter = UserAuthLoginHistoryFilterDto
               .builder()
               .search(StringUtils.isNotBlank(filterDto.search()) ? ("*" + filterDto.search() + "*") : null)
               .activeStatus(1)
               .enableStatus(1)
               .sorting(sorts)
               .build();

        // DATA GENERATE
        Map<String, Object> filter = userAuthLoginHistoryUtil.generateListingFilter(headers, pageNum, pageSize, false, defaultFilter);
        List<String> fields = userAuthLoginHistoryUtil.generateListingFields(headers, requestFields, defaultFilter.sorting(), 0);
        List<Map<String, String>> sorting = userAuthLoginHistoryUtil.generateListingSorting(defaultFilter.sorting());

        // DATA EXECUTE
        Map<String, Object> userAuthLoginHistory = userAuthLoginHistoryService.getList(headers, filter, fields, sorting);

        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(userAuthLoginHistory)
                .build();

    }

    @PostMapping("/v1/user-auth-login-history/list")
    public PayloadApi<?> getList(@RequestParam(required = false) Integer pageNum,
                                       @RequestParam(required = false) Integer pageSize,
                                       @RequestBody UserAuthLoginHistoryFilterDto filterDto,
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
        Map<String, Object> filter = userAuthLoginHistoryUtil.generateListingFilter(headers, pageNum, pageSize, false, filterDto);
        List<String> fields = userAuthLoginHistoryUtil.generateListingFields(headers, requestFields, sorts, 0);
        List<Map<String, String>> sorting = userAuthLoginHistoryUtil.generateListingSorting(sorts);

        // DATA EXECUTE
        Map<String, Object> userAuthLoginHistory = userAuthLoginHistoryService.getList(headers, filter, fields, sorting);

        // RESPONSE
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(userAuthLoginHistory)
                .build();

    }

    @PostMapping("/v1/user-auth-login-history/detail")
    public PayloadApi<?> getDetail(@RequestBody UserAuthLoginHistoryDetailDto userAuthLoginHistoryDetailDto,
                                HttpServletRequest request) {

        Headers headers = headerUtil.initHeader(request);

        // CHECK AUTHORITY
        // authorityUtil.verify(headers, List.of(""), 1);

        // LOGICAL VALIDATION

        // DATA EXECUTE
        Map<String, Object> userAuthLoginHistory = userAuthLoginHistoryService.getDetailByUserAuthLoginHistoryId(headers, userAuthLoginHistoryDetailDto.userAuthLoginHistoryId());

        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(userAuthLoginHistory)
                .build();

    }

    @PostMapping("/v1/user-auth-login-history/create")
    public PayloadApi<?> create(@RequestBody @Valid UserAuthLoginHistoryCreateDto createDto,
                                HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);

        // CHECK AUTHORITY
        // authorityUtil.verify(headers, List.of("", ""), 1);

        // LOGICAL VALIDATION
        userAuthLoginHistoryUtil.createValidation(headers, createDto);

        // DATA MAPPING
        UserAuthLoginHistory userAuthLoginHistory = userAuthLoginHistoryUtil.userAuthLoginHistoryCreateDtoToUserAuthLoginHistory(createDto);

        // DATA GENERATE
        UserAuthLoginHistory userAuthLoginHistoryData = userAuthLoginHistoryUtil.data(headers, userAuthLoginHistory, 0);

        // DATA EXECUTE
        UUID userAuthLoginHistoryId = userAuthLoginHistoryService.save(headers, userAuthLoginHistoryData);

        Map<String, UUID> data = new LinkedHashMap<>();
        data.put("userAuthLoginHistoryId", userAuthLoginHistoryId);

        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(data)
                .build();

    }

    @PostMapping("/v1/user-auth-login-history/update")
    public PayloadApi<?> update(@RequestBody @Valid UserAuthLoginHistoryUpdateDto updateDto,
                                HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);

        // CHECK AUTHORITY
        // authorityUtil.verify(headers, List.of("", ""), 1);

        // LOGICAL VALIDATION
        userAuthLoginHistoryUtil.updateValidation(headers, updateDto);

        // DATA MAPPING
        UserAuthLoginHistory userAuthLoginHistory = userAuthLoginHistoryUtil.userAuthLoginHistoryUpdateDtoToUserAuthLoginHistory(updateDto);

        // DATA GENERATE
        UserAuthLoginHistory userAuthLoginHistoryData = userAuthLoginHistoryUtil.data(headers, userAuthLoginHistory, 1);

        // DATA EXECUTE
        UUID userAuthLoginHistoryId = userAuthLoginHistoryService.save(headers, userAuthLoginHistoryData);

        Map<String, UUID> data = new LinkedHashMap<>();
        data.put("userAuthLoginHistoryId", userAuthLoginHistoryId);

        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(data)
                .build();

    }

}
