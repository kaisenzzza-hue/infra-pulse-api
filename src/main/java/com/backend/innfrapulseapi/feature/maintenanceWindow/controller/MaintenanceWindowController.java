package com.backend.innfrapulseapi.feature.maintenanceWindow.controller;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.PayloadApi;
import com.backend.innfrapulseapi.feature.maintenanceWindow.model.*;
import com.backend.innfrapulseapi.feature.maintenanceWindow.service.MaintenanceWindowService;
import com.backend.innfrapulseapi.feature.maintenanceWindow.util.MaintenanceWindowUtil;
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
public class MaintenanceWindowController {

    private final HeaderUtil headerUtil;
    private final MsgLocaleUtil msgLocaleUtil;
    private final MaintenanceWindowUtil maintenanceWindowUtil;
    private final MaintenanceWindowService maintenanceWindowService;

    @PostMapping("/v1/maintenance-window/list")
    public PayloadApi<?> getList(@RequestParam(required = false) Integer pageNum,
                                 @RequestParam(required = false) Integer pageSize,
                                 @RequestBody(required = false) MaintenanceWindowFilterDto filterDto,
                                 HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        List<Map<String, String>> sorts = filterDto != null && filterDto.sorting() != null ? new ArrayList<>(filterDto.sorting()) : new ArrayList<>();
        Map<String, Object> filter = maintenanceWindowUtil.generateListingFilter(headers, pageNum, pageSize, false, filterDto);
        List<Map<String, String>> sorting = maintenanceWindowUtil.generateListingSorting(sorts);

        Map<String, Object> data = maintenanceWindowService.getMaintenanceWindowList(headers, filter, List.of(), sorting);
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "LISTING_INFORMATION"))
                .error(null)
                .payload(data)
                .build();
    }

    @PostMapping("/v1/maintenance-window/create")
    public PayloadApi<?> create(@RequestBody @Valid MaintenanceWindowCreateDto createDto,
                                HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        maintenanceWindowUtil.createValidation(headers, createDto);
        MaintenanceWindow window = maintenanceWindowUtil.data(headers, createDto);
        UUID id = maintenanceWindowService.save(headers, window);

        return PayloadApi.builder()
                .success(true)
                .code(201)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(Map.of("id", id))
                .build();
    }

    @PatchMapping("/v1/maintenance-window/cancel")
    public PayloadApi<?> cancel(@RequestBody @Valid MaintenanceWindowCancelDto cancelDto,
                                HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        maintenanceWindowService.cancel(headers, cancelDto.id());
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(null)
                .build();
    }
}
