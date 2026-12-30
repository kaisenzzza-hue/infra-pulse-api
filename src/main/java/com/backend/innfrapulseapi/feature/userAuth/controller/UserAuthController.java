package com.backend.innfrapulseapi.feature.userAuth.controller;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.PayloadApi;
import com.backend.innfrapulseapi.feature.userAuth.model.*;
import com.backend.innfrapulseapi.feature.userAuth.service.UserAuthService;
import com.backend.innfrapulseapi.feature.userAuth.util.UserAuthUtil;
import com.backend.innfrapulseapi.util.AuthorityUtil;
import com.backend.innfrapulseapi.util.HeaderUtil;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * Ported from monolith app/userAuth/controller/UserAuthController.java.
 *
 * The monolith injected mail.EmailService and telegram.TelegramBot which are used by the
 * Excel/PDF export endpoints only. The export endpoints are not ported, so those dependencies
 * are dropped.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/rest")
public class UserAuthController {

    private final HeaderUtil headerUtil;
    private final MsgLocaleUtil msgLocaleUtil;
    private final UserAuthUtil userAuthUtil;
    private final UserAuthService userAuthService;
    private final AuthorityUtil authorityUtil;

    @PostMapping("/v1/user-auth/selection/list")
    public PayloadApi<?> getSelectionList(@RequestParam(required = false) Integer pageNum,
                                          @RequestParam(required = false) Integer pageSize,
                                          @RequestBody UserAuthFilterDto filterDto,
                                          HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);
        headers.setRequestFields(List.of(
                "firstName",
                "lastName",
                "fullName",
                "gender",
                "contactPhone"
        ));

        List<String> requestFields =headers.getRequestFields() != null ? new ArrayList<>(headers.getRequestFields()) : new ArrayList<>();
        List<Map<String, String>> sorts = filterDto != null && filterDto.sorting() != null ? new ArrayList<>(filterDto.sorting()) : new ArrayList<>();

        // CHECK AUTHORITY
        // authorityUtil.verify(headers, List.of(""), 1);

        // LOGICAL VALIDATION

        UserAuthFilterDto defaultFilter = UserAuthFilterDto
                .builder()
                .search(StringUtils.isNotBlank(filterDto.search()) ? ("*" + filterDto.search() + "*") : null)
                .activeStatus(1)
                .enableStatus(1)
                .sorting(sorts)
                .build();

        // DATA GENERATE
        Map<String, Object> filter = userAuthUtil.generateListingFilter(headers, pageNum, pageSize, false, defaultFilter);
        List<String> fields = userAuthUtil.generateListingFields(headers, requestFields, defaultFilter.sorting(), 0);
        List<Map<String, String>> sorting = userAuthUtil.generateListingSorting(defaultFilter.sorting());

        // DATA EXECUTE
        Map<String, Object> branch = userAuthService.getList(headers, filter, fields, sorting);

        // DATA RESPONSE
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(branch)
                .build();
    }

    @PostMapping("/v1/user-auth/list")
    public PayloadApi<?> getList(@RequestParam(required = false) Integer pageNum,
                                         @RequestParam(required = false) Integer pageSize,
                                         @RequestBody UserAuthFilterDto filterDto,
                                         HttpServletRequest request){

        // HEADER
        Headers headers = headerUtil.initHeader(request);
        headers.setRequestFields(filterDto != null && filterDto.requestFields() != null ? filterDto.requestFields() : null);

        List<String> requestFields = filterDto != null && filterDto.requestFields() != null ? new ArrayList<>(filterDto.requestFields()) : new ArrayList<>();
        List<Map<String, String>> sorts = filterDto != null && filterDto.sorting() != null ? new ArrayList<>(filterDto.sorting()) : new ArrayList<>();

        // CHECK AUTHORITY
        authorityUtil.verify(headers, List.of("LSTUAU"), 1);

        // LOGICAL VALIDATION

        // DATA MAPPING

        // DATA GENERATE
        Map<String, Object> filter = userAuthUtil.generateListingFilter(headers, pageNum, pageSize, false, filterDto);
        List<String> fields = userAuthUtil.generateListingFields(headers, requestFields, sorts, 0);
        List<Map<String, String>> sorting = userAuthUtil.generateListingSorting(sorts);

        // DATA EXECUTE
        Map<String, Object> branch = userAuthService.getList(headers, filter, fields, sorting);

        // DATA RESPONSE
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(branch)
                .build();
    }

    @PostMapping("/v1/user-auth/detail")
    public PayloadApi<?> getDetail(@RequestBody @Valid UserAuthDetailFilterDto filterDto,
                                   HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);

        // CHECK AUTHORITY
        authorityUtil.verify(headers, List.of("VIWUAU", "DTLUAU"), 1);

        // LOGICAL VALIDATION

        // DATA GENERATE

        // DATA EXECUTE
        Map<String, Object> branch = userAuthService.getDetailByUserAuthId(headers, filterDto.userAuthId());

        // DATA RESPONSE
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(branch)
                .build();
    }

    @PostMapping("/v1/user-auth/create")
    public PayloadApi<?> create(@RequestBody @Valid UserAuthCreateDto userAuthCreateDto,
                                HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);

        // CHECK AUTHORITY
        authorityUtil.verify(headers, List.of("SAVUAU", "CRTUAU"), 1);

        // LOGICAL VALIDATION
        userAuthUtil.createValidation(headers, userAuthCreateDto);

        // DATA MAPPING
        UserAuth userAuth = userAuthUtil.userAuthCreateDtoToUserAuth(userAuthCreateDto);

        // DATA GENERATE
        UserAuth userAuthData = userAuthUtil.data(headers, userAuth, 0);

        // DATA EXECUTE
        UUID userAuthId = userAuthService.save(headers, userAuthData);

        Map<String, UUID> data = new LinkedHashMap<>();
        data.put("userAuthId", userAuthId);

        // DATA RESPONSE
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(data)
                .build();

    }

    @PostMapping("/v1/user-auth/update")
    public PayloadApi<?> update(@RequestBody @Valid UserAuthUpdateDto updateDto,
                                HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);

        // CHECK AUTHORITY
        authorityUtil.verify(headers, List.of("SAVUAU", "UPDUAU"), 1);

        // LOGICAL VALIDATION
        userAuthUtil.updateValidation(headers, updateDto);

        // DATA MAPPING
        UserAuth userAuth = userAuthUtil.userAuthUpdateDtoToUserAuth(updateDto);

        // DATA GENERATE
        UserAuth userAuthData = userAuthUtil.data(headers, userAuth, 1);

        // DATA EXECUTE
        UUID userAuthId = userAuthService.save(headers, userAuthData);

        Map<String, UUID> data = new LinkedHashMap<>();
        data.put("userAuthId", userAuthId);

        // DATA RESPONSE
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(data)
                .build();
    }

}
