package com.backend.innfrapulseapi.feature.monitoringTemplate.controller;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.PayloadApi;
import com.backend.innfrapulseapi.feature.monitoringTemplate.model.*;
import com.backend.innfrapulseapi.feature.monitoringTemplate.service.MonitoringTemplateService;
import com.backend.innfrapulseapi.feature.monitoringTemplate.util.MonitoringTemplateUtil;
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
public class MonitoringTemplateController {

    private final HeaderUtil headerUtil;
    private final MsgLocaleUtil msgLocaleUtil;
    private final MonitoringTemplateUtil monitoringTemplateUtil;
    private final MonitoringTemplateService monitoringTemplateService;

    @PostMapping("/v1/monitoring-template/list")
    public PayloadApi<?> getList(@RequestParam(required = false) Integer pageNum,
                                 @RequestParam(required = false) Integer pageSize,
                                 @RequestBody(required = false) MonitoringTemplateFilterDto filterDto,
                                 HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        List<String> requestFields = filterDto != null && filterDto.requestFields() != null ? new ArrayList<>(filterDto.requestFields()) : new ArrayList<>();
        headers.setRequestFields(requestFields);
        List<Map<String, String>> sorts = filterDto != null && filterDto.sorting() != null ? new ArrayList<>(filterDto.sorting()) : new ArrayList<>();

        Map<String, Object> filter = monitoringTemplateUtil.generateListingFilter(headers, pageNum, pageSize, false, filterDto);
        List<String> fields = monitoringTemplateUtil.generateListingFields(headers, requestFields, sorts);
        List<Map<String, String>> sorting = monitoringTemplateUtil.generateListingSorting(sorts);

        Map<String, Object> data = monitoringTemplateService.getTemplateList(headers, filter, fields, sorting);
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "LISTING_INFORMATION"))
                .error(null)
                .payload(data)
                .build();
    }

    @PostMapping("/v1/monitoring-template/detail")
    public PayloadApi<?> getDetail(@RequestBody @Valid MonitoringTemplateDetailFilterDto filterDto,
                                   HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        Map<String, Object> detail = monitoringTemplateService.getDetailByTemplateId(headers, filterDto.id());
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "INFORMATION_DETAIL"))
                .error(null)
                .payload(detail)
                .build();
    }

    @PostMapping("/v1/monitoring-template/create")
    public PayloadApi<?> create(@RequestBody @Valid MonitoringTemplateCreateDto createDto,
                                HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        monitoringTemplateUtil.createValidation(headers, createDto);
        MonitoringTemplate template = monitoringTemplateUtil.data(headers, createDto);
        UUID id = monitoringTemplateService.save(headers, template);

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
}
