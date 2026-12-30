package com.backend.innfrapulseapi.feature.systemRole.controller;

import com.backend.innfrapulseapi.feature.systemRole.model.*;
import com.backend.innfrapulseapi.feature.systemRole.service.SystemRoleService;
import com.backend.innfrapulseapi.feature.systemRole.util.SystemRoleUtil;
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
public class SystemRoleController {

    private final HeaderUtil headerUtil;
    private final MsgLocaleUtil msgLocaleUtil;
    private final AuthorityUtil authorityUtil;
    private final SystemRoleUtil systemRoleUtil;
    private final SystemRoleService systemRoleService;
    private final TitleUtil titleUtil;

    @PostMapping("/v1/system-role/selection/list")
    public PayloadApi<?> getSelectionList(@RequestParam(required = false) Integer pageNum,
                                          @RequestParam(required = false) Integer pageSize,
                                          @RequestBody SystemRoleFilterDto filterDto,
                                          HttpServletRequest request) {

        // HEADERS
        Headers headers = headerUtil.initHeader(request);
        headers.setRequestFields(List.of(""));

        List<String> requestFields = headers.getRequestFields() != null ? new ArrayList<>(headers.getRequestFields()) : new ArrayList<>();
        List<Map<String, String>> sorts = filterDto != null && filterDto.sorting() != null ? new ArrayList<>(filterDto.sorting()) : new ArrayList<>();

        // CHECK AUTHORITY
        // authorityUtil.verify(headers, List.of(""), 1);

        // LOGICAL VALIDATION

        List<UUID> excludeSystemRoleIds = (filterDto != null && filterDto.excludeSystemRoleIds() != null) ? new ArrayList<>(filterDto.excludeSystemRoleIds()) : new ArrayList<>();
        excludeSystemRoleIds.add(UUID.fromString("28e42b39-b375-4269-869f-4dd68c36ee2a"));

        SystemRoleFilterDto defaultFilter = SystemRoleFilterDto
                .builder()
                .search(StringUtils.isNotBlank(filterDto.search()) ? ("*" + filterDto.search() + "*") : null)
                .excludeSystemRoleIds(excludeSystemRoleIds)
                .activeStatus(filterDto.activeStatus())
                .enableStatus(filterDto.enableStatus())
                .requestFields(requestFields)
                .sorting(sorts)
                .build();

        // DATA GENERATE
        Map<String, Object> filter = systemRoleUtil.generateListingFilter(headers, pageNum, pageSize, false, defaultFilter);
        List<String> fields = systemRoleUtil.generateListingFields(headers, requestFields, sorts);
        List<Map<String, String>> sorting = systemRoleUtil.generateListingSorting(sorts);

        // DATA_EXECUTE
        Map<String, Object> systemRolesSelection = systemRoleService.getSystemRoleList(headers, filter, fields, sorting);

        // DATA_RESPONSE
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "LISTING_INFORMATION"))
                .error(null)
                .payload(systemRolesSelection)
                .build();
    }

    @PostMapping("/v1/system-role/list")
    public PayloadApi<?> getList(@RequestParam(required = false) Integer pageNum,
                                 @RequestParam(required = false) Integer pageSize,
                                 @RequestBody SystemRoleFilterDto filterDto,
                                 HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);
        headers.setRequestFields(filterDto != null && filterDto.requestFields() != null ? filterDto.requestFields() : null);

        List<String> requestFields = filterDto != null && filterDto.requestFields() != null ? new ArrayList<>(filterDto.requestFields()) : new ArrayList<>();
        List<Map<String, String>> sorts = filterDto != null && filterDto.sorting() != null ? new ArrayList<>(filterDto.sorting()) : new ArrayList<>();

        // CHECK AUTHORITY
        authorityUtil.verify(headers, List.of("LSTSSR"), 1);

        // LOGICAL VALIDATION

        // DATA GENERATE
        Map<String, Object> filter = systemRoleUtil.generateListingFilter(headers, pageNum, pageSize, false, filterDto);
        List<String> fields = systemRoleUtil.generateListingFields(headers, requestFields, sorts);
        List<Map<String, String>> sorting = systemRoleUtil.generateListingSorting(sorts);

        // DATA EXECUTE
        Map<String, Object> systemRoles = systemRoleService.getSystemRoleList(headers, filter, fields, sorting);

        // DATA RESPONSE
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "LISTING_INFORMATION"))
                .error(null)
                .payload(systemRoles)
                .build();
    }

    @PostMapping("/v1/system-role/detail")
    public PayloadApi<?> getDetail(@RequestBody @Valid SystemRoleDetailFilterDto filterDto,
                                   HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);

        // CHECK AUTHORITY
        authorityUtil.verify(headers, List.of("VIWSSR", "DTLSSR"), 1);

        // LOGICAL VALIDATION

        // DATA EXECUTE
        Map<String, Object> systemRoleDetail = systemRoleService.getDetailBySystemRoleId(headers, filterDto.systemRoleId());

        // DATA RESPONSE
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "INFORMATION_DETAIL"))
                .error(null)
                .payload(systemRoleDetail)
                .build();
    }

    @PostMapping("/v1/system-role/create")
    public PayloadApi<?> create(@RequestBody @Valid SystemRoleCreateDto createDto,
                                HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);

        // CHECK AUTHORITY
        authorityUtil.verify(headers, List.of("SAVSSR", "CRTSSR"), 1);

        // LOGICAL VALIDATION
        systemRoleUtil.createValidation(headers, createDto);

        // DATA MAPPING
        SystemRole systemRole = systemRoleUtil.systemRoleCreateDtoToSystemRole(createDto);

        // DATA GENERATE
        SystemRole systemRoleData = systemRoleUtil.data(headers, systemRole, 0);

        // DATA EXECUTE
        UUID systemRoleId = systemRoleService.save(headers, systemRoleData);

        Map<String, UUID> data = new LinkedHashMap<>();
        data.put("systemRoleId", systemRoleId);

        // DATA RESPONSE
        return PayloadApi.builder()
                .success(true)
                .code(201)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(data)
                .build();
    }

    @PutMapping("/v1/system-role/update")
    public PayloadApi<?> update(@RequestBody @Valid SystemRoleUpdateDto updateDto,
                                HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);

        // CHECK AUTHORITY
        authorityUtil.verify(headers, List.of("SAVSSR", "UPDSSR"), 1);

        // LOGICAL VALIDATION
        systemRoleUtil.updateValidation(headers, updateDto);

        // DATA MAPPING
        SystemRole systemRole = systemRoleUtil.systemRoleUpdateDtoToSystemRole(updateDto);

        // DATA GENERATE
        SystemRole systemRoleData = systemRoleUtil.data(headers, systemRole, 1);

        // DATA EXECUTE
        UUID systemRoleId = systemRoleService.save(headers, systemRoleData);

        Map<String, UUID> data = new LinkedHashMap<>();
        data.put("systemRoleId", systemRoleId);

        // DATA RESPONSE
        return PayloadApi.builder()
                .success(true)
                .code(201)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(data)
                .build();
    }

    @PostMapping("/v1/system-role/system-role-title/list")
    public PayloadApi<?> getSystemRoleTitleList(@RequestBody @Valid TitleFilterDto filterDto,
                                               HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);

        List<Map<String, Object>> data = titleUtil.getList(headers, "company_system_role_title", "company_system_role_id", filterDto.parentId(), "role_title");

        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(data)
                .build();

    }

    @PostMapping("/v1/system-role/system-role-title/save")
    public PayloadApi<?> saveSystemRoleTitle(@RequestBody @Valid SaveTitleDto saveDto,
                                            HttpServletRequest request) {

        // HEADER
        Headers headers = headerUtil.initHeader(request);

        titleUtil.save(headers, "company_system_role_title", "company_system_role_id", "role_title", saveDto);

        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(null)
                .build();

    }

}
