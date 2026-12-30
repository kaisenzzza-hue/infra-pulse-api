package com.backend.innfrapulseapi.feature.dashboard.controller;

import com.backend.innfrapulseapi.base.PayloadApi;
import com.backend.innfrapulseapi.feature.dashboard.service.DashboardService;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/rest")
public class DashboardController {

    private final DashboardService dashboardService;
    private final MsgLocaleUtil msgLocaleUtil;

    @GetMapping("/v1/dashboard/overview")
    public PayloadApi<?> getOverview(HttpServletRequest request) {
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "INFORMATION_DETAIL"))
                .error(null)
                .payload(dashboardService.getOverview())
                .build();
    }

    @GetMapping("/v1/dashboard/health-summary")
    public PayloadApi<?> getHealthSummary(HttpServletRequest request) {
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "INFORMATION_DETAIL"))
                .error(null)
                .payload(dashboardService.getHealthSummary())
                .build();
    }
}
