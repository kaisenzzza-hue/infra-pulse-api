package com.backend.innfrapulseapi.feature.auditLog.controller;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.PayloadApi;
import com.backend.innfrapulseapi.feature.auditLog.model.AuditLogFilterDto;
import com.backend.innfrapulseapi.feature.auditLog.service.AuditLogService;
import com.backend.innfrapulseapi.util.HeaderUtil;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/rest")
public class AuditLogController {

    private final HeaderUtil headerUtil;
    private final MsgLocaleUtil msgLocaleUtil;
    private final AuditLogService auditLogService;

    @PostMapping("/v1/audit-log/list")
    public PayloadApi<?> getList(@RequestParam(required = false) Integer pageNum,
                                 @RequestParam(required = false) Integer pageSize,
                                 @RequestBody(required = false) AuditLogFilterDto filterDto,
                                 HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        Map<String, Object> filter = new LinkedHashMap<>();
        filter.put("search", filterDto != null ? filterDto.search() : null);
        filter.put("actor", filterDto != null ? filterDto.actor() : null);
        filter.put("action", filterDto != null ? filterDto.action() : null);
        filter.put("resourceType", filterDto != null ? filterDto.resourceType() : null);
        filter.put("resourceId", filterDto != null ? filterDto.resourceId() : null);
        filter.put("pageNum", pageNum != null && pageNum > 0 ? pageNum : 1);
        filter.put("pageSize", pageSize != null && pageSize > 0 && pageSize < 501 ? pageSize : 25);

        List<Map<String, String>> sorting = new ArrayList<>();
        Map<String, Object> data = auditLogService.getAuditLogList(headers, filter, sorting);
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "LISTING_INFORMATION"))
                .error(null)
                .payload(data)
                .build();
    }
}
