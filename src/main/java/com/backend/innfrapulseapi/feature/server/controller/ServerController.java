package com.backend.innfrapulseapi.feature.server.controller;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.PayloadApi;
import com.backend.innfrapulseapi.collector.model.CalculatedHostMetrics;
import com.backend.innfrapulseapi.collector.scheduler.CollectionSchedulerService;
import com.backend.innfrapulseapi.feature.server.model.*;
import com.backend.innfrapulseapi.feature.server.repository.ServerRepository;
import com.backend.innfrapulseapi.feature.server.service.ServerService;
import com.backend.innfrapulseapi.feature.server.util.ServerUtil;
import com.backend.innfrapulseapi.metrics.LatestMetricsCache;
import com.backend.innfrapulseapi.metrics.PrometheusMetricsRegistry;
import com.backend.innfrapulseapi.util.HeaderUtil;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/rest")
public class ServerController {

    private final HeaderUtil headerUtil;
    private final MsgLocaleUtil msgLocaleUtil;
    private final ServerUtil serverUtil;
    private final ServerService serverService;
    private final ServerRepository serverRepository;
    private final CollectionSchedulerService collectionSchedulerService;
    private final LatestMetricsCache latestMetricsCache;
    private final PrometheusMetricsRegistry prometheusMetricsRegistry;

    @PostMapping("/v1/server/list")
    public PayloadApi<?> getList(@RequestParam(required = false) Integer pageNum,
                                 @RequestParam(required = false) Integer pageSize,
                                 @RequestBody(required = false) ServerFilterDto filterDto,
                                 HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        List<String> requestFields = filterDto != null && filterDto.requestFields() != null ? new ArrayList<>(filterDto.requestFields()) : new ArrayList<>();
        headers.setRequestFields(requestFields);
        List<Map<String, String>> sorts = filterDto != null && filterDto.sorting() != null ? new ArrayList<>(filterDto.sorting()) : new ArrayList<>();

        Map<String, Object> filter = serverUtil.generateListingFilter(headers, pageNum, pageSize, false, filterDto);
        List<String> fields = serverUtil.generateListingFields(headers, requestFields, sorts);
        List<Map<String, String>> sorting = serverUtil.generateListingSorting(sorts);

        Map<String, Object> data = serverService.getServerList(headers, filter, fields, sorting);
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "LISTING_INFORMATION"))
                .error(null)
                .payload(data)
                .build();
    }

    @PostMapping("/v1/server/detail")
    public PayloadApi<?> getDetail(@RequestBody @Valid ServerDetailFilterDto filterDto,
                                   HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        Map<String, Object> detail = serverService.getDetailByServerId(headers, filterDto.id());
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "INFORMATION_DETAIL"))
                .error(null)
                .payload(detail)
                .build();
    }

    @PostMapping("/v1/server/create")
    public PayloadApi<?> create(@RequestBody @Valid ServerCreateDto createDto,
                                HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        serverUtil.createValidation(headers, createDto);
        Server server = serverUtil.createDtoToServer(createDto);
        Server dataObj = serverUtil.data(headers, server, 0);
        UUID id = serverService.save(headers, dataObj);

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

    @PutMapping("/v1/server/update")
    public PayloadApi<?> update(@RequestBody @Valid ServerUpdateDto updateDto,
                                HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        serverUtil.updateValidation(headers, updateDto);
        Server server = serverUtil.updateDtoToServer(updateDto);
        Server dataObj = serverUtil.data(headers, server, 1);
        UUID id = serverService.save(headers, dataObj);

        if (!Boolean.TRUE.equals(dataObj.getEnabled())) {
            latestMetricsCache.evict(id);
            prometheusMetricsRegistry.removeServerMetrics(id);
        }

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

    @PatchMapping("/v1/server/status")
    public PayloadApi<?> updateStatus(@RequestBody @Valid ServerStatusDto statusDto,
                                      HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        serverService.updateStatus(headers, statusDto.id(), statusDto.enabled());
        if (!statusDto.enabled()) {
            latestMetricsCache.evict(statusDto.id());
            prometheusMetricsRegistry.removeServerMetrics(statusDto.id());
        }
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(null)
                .build();
    }

    @DeleteMapping("/v1/server/delete")
    public PayloadApi<?> delete(@RequestBody @Valid ServerDetailFilterDto filterDto,
                                HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        serverService.decommission(headers, filterDto.id());
        latestMetricsCache.evict(filterDto.id());
        prometheusMetricsRegistry.removeServerMetrics(filterDto.id());
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(null)
                .build();
    }

    @PostMapping("/v1/server/test-connection")
    public PayloadApi<?> testConnection(@RequestBody @Valid ServerDetailFilterDto filterDto,
                                        HttpServletRequest request) {
        Server server = requireServer(request, filterDto.id());
        Map<String, Object> result = collectionSchedulerService.testConnection(server);
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(result)
                .build();
    }

    @PostMapping("/v1/server/collect-now")
    public PayloadApi<?> collectNow(@RequestBody @Valid ServerDetailFilterDto filterDto,
                                    HttpServletRequest request) {
        Server server = requireServer(request, filterDto.id());
        boolean queued = collectionSchedulerService.submitCollection(server);
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(Map.of("serverId", server.getId(), "queued", queued))
                .build();
    }

    @PostMapping("/v1/server/metrics/latest")
    public PayloadApi<?> getLatestMetrics(@RequestBody @Valid ServerDetailFilterDto filterDto,
                                          HttpServletRequest request) {
        requireServer(request, filterDto.id());
        CalculatedHostMetrics metrics = latestMetricsCache.getLatest(filterDto.id());
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "INFORMATION_DETAIL"))
                .error(null)
                .payload(metrics)
                .build();
    }

    @PostMapping("/v1/server/collection-history")
    public PayloadApi<?> getCollectionHistory(@RequestParam(defaultValue = "25") Integer limit,
                                              @RequestBody @Valid ServerDetailFilterDto filterDto,
                                              HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        List<Map<String, Object>> history = serverService.getCollectionHistory(headers, filterDto.id(), limit);
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "LISTING_INFORMATION"))
                .error(null)
                .payload(history)
                .build();
    }

    @PostMapping("/v1/server/effective-config")
    public PayloadApi<?> getEffectiveConfig(@RequestBody @Valid ServerDetailFilterDto filterDto,
                                            HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        Map<String, Object> config = serverService.getEffectiveConfig(headers, filterDto.id());
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "INFORMATION_DETAIL"))
                .error(null)
                .payload(config)
                .build();
    }

    private Server requireServer(HttpServletRequest request, UUID id) {
        Server server = serverRepository.findByServerId(id);
        if (server == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, msgLocaleUtil.setMessage(request, "RECORD_NOT_FOUND"));
        }
        return server;
    }
}
