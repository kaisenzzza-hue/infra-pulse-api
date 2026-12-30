package com.backend.innfrapulseapi.feature.alertRule.controller;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.PayloadApi;
import com.backend.innfrapulseapi.feature.alertRule.model.*;
import com.backend.innfrapulseapi.feature.alertRule.service.AlertRuleService;
import com.backend.innfrapulseapi.feature.alertRule.util.AlertRuleUtil;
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
public class AlertRuleController {

    private final HeaderUtil headerUtil;
    private final MsgLocaleUtil msgLocaleUtil;
    private final AlertRuleUtil alertRuleUtil;
    private final AlertRuleService alertRuleService;

    @PostMapping("/v1/alert-rule/list")
    public PayloadApi<?> getList(@RequestParam(required = false) Integer pageNum,
                                 @RequestParam(required = false) Integer pageSize,
                                 @RequestBody(required = false) AlertRuleFilterDto filterDto,
                                 HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        List<String> requestFields = filterDto != null && filterDto.requestFields() != null ? new ArrayList<>(filterDto.requestFields()) : new ArrayList<>();
        headers.setRequestFields(requestFields);
        List<Map<String, String>> sorts = filterDto != null && filterDto.sorting() != null ? new ArrayList<>(filterDto.sorting()) : new ArrayList<>();

        Map<String, Object> filter = alertRuleUtil.generateListingFilter(headers, pageNum, pageSize, false, filterDto);
        List<String> fields = alertRuleUtil.generateListingFields(headers, requestFields, sorts);
        List<Map<String, String>> sorting = alertRuleUtil.generateListingSorting(sorts);

        Map<String, Object> data = alertRuleService.getAlertRuleList(headers, filter, fields, sorting);
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "LISTING_INFORMATION"))
                .error(null)
                .payload(data)
                .build();
    }

    @PostMapping("/v1/alert-rule/detail")
    public PayloadApi<?> getDetail(@RequestBody @Valid AlertRuleDetailFilterDto filterDto,
                                   HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        Map<String, Object> detail = alertRuleService.getDetailByAlertRuleId(headers, filterDto.id());
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "INFORMATION_DETAIL"))
                .error(null)
                .payload(detail)
                .build();
    }

    @PostMapping("/v1/alert-rule/create")
    public PayloadApi<?> create(@RequestBody @Valid AlertRuleCreateDto createDto,
                                HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        alertRuleUtil.createValidation(headers, createDto);
        AlertRule rule = alertRuleUtil.createDtoToAlertRule(createDto);
        AlertRule dataObj = alertRuleUtil.data(headers, rule, 0);
        UUID id = alertRuleService.save(headers, dataObj);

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

    @PutMapping("/v1/alert-rule/update")
    public PayloadApi<?> update(@RequestBody @Valid AlertRuleUpdateDto updateDto,
                                HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        alertRuleUtil.updateValidation(headers, updateDto);
        AlertRule rule = alertRuleUtil.updateDtoToAlertRule(updateDto);
        AlertRule dataObj = alertRuleUtil.data(headers, rule, 1);
        UUID id = alertRuleService.save(headers, dataObj);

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

    @PatchMapping("/v1/alert-rule/status")
    public PayloadApi<?> updateStatus(@RequestBody @Valid AlertRuleStatusDto statusDto,
                                      HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        alertRuleService.updateStatus(headers, statusDto.id(), statusDto.enabled());
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(null)
                .build();
    }
}
