package com.backend.innfrapulseapi.feature.incident.controller;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.PayloadApi;
import com.backend.innfrapulseapi.feature.incident.model.*;
import com.backend.innfrapulseapi.feature.incident.service.IncidentService;
import com.backend.innfrapulseapi.feature.incident.util.IncidentUtil;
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
public class IncidentController {

    private final HeaderUtil headerUtil;
    private final MsgLocaleUtil msgLocaleUtil;
    private final IncidentUtil incidentUtil;
    private final IncidentService incidentService;

    @PostMapping("/v1/incident/list")
    public PayloadApi<?> getList(@RequestParam(required = false) Integer pageNum,
                                 @RequestParam(required = false) Integer pageSize,
                                 @RequestBody(required = false) IncidentFilterDto filterDto,
                                 HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        List<String> requestFields = filterDto != null && filterDto.requestFields() != null ? new ArrayList<>(filterDto.requestFields()) : new ArrayList<>();
        headers.setRequestFields(requestFields);
        List<Map<String, String>> sorts = filterDto != null && filterDto.sorting() != null ? new ArrayList<>(filterDto.sorting()) : new ArrayList<>();

        Map<String, Object> filter = incidentUtil.generateListingFilter(headers, pageNum, pageSize, false, filterDto);
        List<String> fields = incidentUtil.generateListingFields(headers, requestFields, sorts);
        List<Map<String, String>> sorting = incidentUtil.generateListingSorting(sorts);

        Map<String, Object> data = incidentService.getIncidentList(headers, filter, fields, sorting);
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "LISTING_INFORMATION"))
                .error(null)
                .payload(data)
                .build();
    }

    @PostMapping("/v1/incident/detail")
    public PayloadApi<?> getDetail(@RequestBody @Valid IncidentDetailFilterDto filterDto,
                                   HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        Map<String, Object> detail = incidentService.getDetailByIncidentId(headers, filterDto.id());
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "INFORMATION_DETAIL"))
                .error(null)
                .payload(detail)
                .build();
    }

    @PatchMapping("/v1/incident/acknowledge")
    public PayloadApi<?> acknowledge(@RequestBody @Valid IncidentActionDto actionDto,
                                     HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        Long version = incidentService.acknowledge(headers, actionDto);
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(Map.of("id", actionDto.id(), "version", version))
                .build();
    }

    @PatchMapping("/v1/incident/resolve")
    public PayloadApi<?> resolve(@RequestBody @Valid IncidentActionDto actionDto,
                                 HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        Long version = incidentService.resolve(headers, actionDto);
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(Map.of("id", actionDto.id(), "version", version))
                .build();
    }

    @PatchMapping("/v1/incident/assign")
    public PayloadApi<?> assign(@RequestBody @Valid IncidentActionDto actionDto,
                                HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        Long version = incidentService.assign(headers, actionDto);
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(Map.of("id", actionDto.id(), "version", version))
                .build();
    }

    @PostMapping("/v1/incident/note")
    public PayloadApi<?> addNote(@RequestBody @Valid IncidentActionDto actionDto,
                                 HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        Long version = incidentService.addNote(headers, actionDto);
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(Map.of("id", actionDto.id(), "version", version))
                .build();
    }
}
