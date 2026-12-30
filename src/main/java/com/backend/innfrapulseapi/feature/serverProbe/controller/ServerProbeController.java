package com.backend.innfrapulseapi.feature.serverProbe.controller;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.PayloadApi;
import com.backend.innfrapulseapi.feature.serverProbe.model.*;
import com.backend.innfrapulseapi.feature.serverProbe.service.ServerProbeService;
import com.backend.innfrapulseapi.feature.serverProbe.util.ServerProbeUtil;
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
public class ServerProbeController {

    private final HeaderUtil headerUtil;
    private final MsgLocaleUtil msgLocaleUtil;
    private final ServerProbeUtil serverProbeUtil;
    private final ServerProbeService serverProbeService;

    @PostMapping("/v1/server-probe/list")
    public PayloadApi<?> getList(@RequestParam(required = false) Integer pageNum,
                                 @RequestParam(required = false) Integer pageSize,
                                 @RequestBody(required = false) ServerProbeFilterDto filterDto,
                                 HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        List<String> requestFields = filterDto != null && filterDto.requestFields() != null ? new ArrayList<>(filterDto.requestFields()) : new ArrayList<>();
        headers.setRequestFields(requestFields);
        List<Map<String, String>> sorts = filterDto != null && filterDto.sorting() != null ? new ArrayList<>(filterDto.sorting()) : new ArrayList<>();

        Map<String, Object> filter = serverProbeUtil.generateListingFilter(headers, pageNum, pageSize, false, filterDto);
        List<String> fields = serverProbeUtil.generateListingFields(headers, requestFields, sorts);
        List<Map<String, String>> sorting = serverProbeUtil.generateListingSorting(sorts);

        Map<String, Object> data = serverProbeService.getProbeList(headers, filter, fields, sorting);
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "LISTING_INFORMATION"))
                .error(null)
                .payload(data)
                .build();
    }

    @PostMapping("/v1/server-probe/detail")
    public PayloadApi<?> getDetail(@RequestBody @Valid ServerProbeDetailFilterDto filterDto,
                                   HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        Map<String, Object> detail = serverProbeService.getDetailByProbeId(headers, filterDto.id());
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "INFORMATION_DETAIL"))
                .error(null)
                .payload(detail)
                .build();
    }

    @PostMapping("/v1/server-probe/create")
    public PayloadApi<?> create(@RequestBody @Valid ServerProbeCreateDto createDto,
                                HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        serverProbeUtil.createValidation(headers, createDto);
        ServerProbe probe = serverProbeUtil.createDtoToServerProbe(createDto);
        ServerProbe dataObj = serverProbeUtil.data(headers, probe, 0);
        UUID id = serverProbeService.save(headers, dataObj);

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

    @PutMapping("/v1/server-probe/update")
    public PayloadApi<?> update(@RequestBody @Valid ServerProbeUpdateDto updateDto,
                                HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        serverProbeUtil.updateValidation(headers, updateDto);
        ServerProbe probe = serverProbeUtil.updateDtoToServerProbe(updateDto);
        ServerProbe dataObj = serverProbeUtil.data(headers, probe, 1);
        UUID id = serverProbeService.save(headers, dataObj);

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
