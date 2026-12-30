package com.backend.innfrapulseapi.feature.serverGroup.controller;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.PayloadApi;
import com.backend.innfrapulseapi.feature.serverGroup.model.*;
import com.backend.innfrapulseapi.feature.serverGroup.service.ServerGroupService;
import com.backend.innfrapulseapi.feature.serverGroup.util.ServerGroupUtil;
import com.backend.innfrapulseapi.util.HeaderUtil;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/rest")
public class ServerGroupController {

    private final HeaderUtil headerUtil;
    private final MsgLocaleUtil msgLocaleUtil;
    private final ServerGroupUtil serverGroupUtil;
    private final ServerGroupService serverGroupService;

    @PostMapping("/v1/server-group/selection/list")
    public PayloadApi<?> getSelectionList(@RequestParam(required = false) Integer pageNum,
                                          @RequestParam(required = false) Integer pageSize,
                                          @RequestBody(required = false) ServerGroupFilterDto filterDto,
                                          HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        List<String> requestFields = List.of();
        List<Map<String, String>> sorts = filterDto != null && filterDto.sorting() != null ? new ArrayList<>(filterDto.sorting()) : new ArrayList<>();

        Map<String, Object> filter = serverGroupUtil.generateListingFilter(headers, pageNum, pageSize, false, filterDto);
        List<String> fields = serverGroupUtil.generateListingFields(headers, requestFields, sorts);
        List<Map<String, String>> sorting = serverGroupUtil.generateListingSorting(sorts);

        Map<String, Object> data = serverGroupService.getServerGroupList(headers, filter, fields, sorting);
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "LISTING_INFORMATION"))
                .error(null)
                .payload(data)
                .build();
    }

    @PostMapping("/v1/server-group/list")
    public PayloadApi<?> getList(@RequestParam(required = false) Integer pageNum,
                                 @RequestParam(required = false) Integer pageSize,
                                 @RequestBody(required = false) ServerGroupFilterDto filterDto,
                                 HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        List<String> requestFields = filterDto != null && filterDto.requestFields() != null ? new ArrayList<>(filterDto.requestFields()) : new ArrayList<>();
        headers.setRequestFields(requestFields);
        List<Map<String, String>> sorts = filterDto != null && filterDto.sorting() != null ? new ArrayList<>(filterDto.sorting()) : new ArrayList<>();

        Map<String, Object> filter = serverGroupUtil.generateListingFilter(headers, pageNum, pageSize, false, filterDto);
        List<String> fields = serverGroupUtil.generateListingFields(headers, requestFields, sorts);
        List<Map<String, String>> sorting = serverGroupUtil.generateListingSorting(sorts);

        Map<String, Object> data = serverGroupService.getServerGroupList(headers, filter, fields, sorting);
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "LISTING_INFORMATION"))
                .error(null)
                .payload(data)
                .build();
    }

    @PostMapping("/v1/server-group/detail")
    public PayloadApi<?> getDetail(@RequestBody @Valid ServerGroupDetailFilterDto filterDto,
                                   HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        Map<String, Object> detail = serverGroupService.getDetailByServerGroupId(headers, filterDto.id());
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "INFORMATION_DETAIL"))
                .error(null)
                .payload(detail)
                .build();
    }

    @PostMapping("/v1/server-group/create")
    public PayloadApi<?> create(@RequestBody @Valid ServerGroupCreateDto createDto,
                                HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        serverGroupUtil.createValidation(headers, createDto);
        ServerGroup serverGroup = serverGroupUtil.createDtoToServerGroup(createDto);
        ServerGroup dataObj = serverGroupUtil.data(headers, serverGroup, 0);
        UUID id = serverGroupService.save(headers, dataObj);

        Map<String, UUID> payload = new LinkedHashMap<>();
        payload.put("id", id);
        return PayloadApi.builder()
                .success(true)
                .code(201)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(payload)
                .build();
    }

    @PutMapping("/v1/server-group/update")
    public PayloadApi<?> update(@RequestBody @Valid ServerGroupUpdateDto updateDto,
                                HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        serverGroupUtil.updateValidation(headers, updateDto);
        ServerGroup serverGroup = serverGroupUtil.updateDtoToServerGroup(updateDto);
        ServerGroup dataObj = serverGroupUtil.data(headers, serverGroup, 1);
        UUID id = serverGroupService.save(headers, dataObj);

        Map<String, UUID> payload = new LinkedHashMap<>();
        payload.put("id", id);
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(payload)
                .build();
    }
}
