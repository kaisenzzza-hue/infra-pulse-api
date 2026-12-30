package com.backend.innfrapulseapi.feature.sshCredential.controller;

import com.backend.innfrapulseapi.base.Headers;
import com.backend.innfrapulseapi.base.PayloadApi;
import com.backend.innfrapulseapi.feature.sshCredential.model.*;
import com.backend.innfrapulseapi.feature.sshCredential.service.SshCredentialService;
import com.backend.innfrapulseapi.feature.sshCredential.util.SshCredentialUtil;
import com.backend.innfrapulseapi.util.HeaderUtil;
import com.backend.innfrapulseapi.util.MsgLocaleUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/rest")
public class SshCredentialController {

    private final HeaderUtil headerUtil;
    private final MsgLocaleUtil msgLocaleUtil;
    private final SshCredentialUtil sshCredentialUtil;
    private final SshCredentialService sshCredentialService;

    @PostMapping("/v1/ssh-credential/selection/list")
    public PayloadApi<?> getSelectionList(@RequestParam(required = false) Integer pageNum,
                                          @RequestParam(required = false) Integer pageSize,
                                          @RequestBody(required = false) SshCredentialFilterDto filterDto,
                                          HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        Map<String, Object> filter = sshCredentialUtil.generateListingFilter(pageNum, pageSize, true, filterDto);
        Map<String, Object> data = sshCredentialService.getList(headers, filter, List.of(), List.of());
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "LISTING_INFORMATION"))
                .error(null)
                .payload(data)
                .build();
    }

    @PostMapping("/v1/ssh-credential/list")
    public PayloadApi<?> getList(@RequestParam(required = false) Integer pageNum,
                                 @RequestParam(required = false) Integer pageSize,
                                 @RequestBody(required = false) SshCredentialFilterDto filterDto,
                                 HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        Map<String, Object> filter = sshCredentialUtil.generateListingFilter(pageNum, pageSize, false, filterDto);
        Map<String, Object> data = sshCredentialService.getList(headers, filter, List.of(), List.of());
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "LISTING_INFORMATION"))
                .error(null)
                .payload(data)
                .build();
    }

    @PostMapping("/v1/ssh-credential/detail")
    public PayloadApi<?> getDetail(@RequestBody @Valid SshCredentialDetailFilterDto filterDto,
                                   HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        Map<String, Object> detail = sshCredentialService.getDetailById(headers, filterDto.id());
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "INFORMATION_DETAIL"))
                .error(null)
                .payload(detail)
                .build();
    }

    @PostMapping("/v1/ssh-credential/create")
    public PayloadApi<?> create(@RequestBody @Valid SshCredentialCreateDto createDto,
                                HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        sshCredentialUtil.createValidation(headers, createDto);
        SshCredential entity = sshCredentialUtil.buildCreateEntity(headers, createDto);
        UUID id = sshCredentialService.save(headers, entity);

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

    @PutMapping("/v1/ssh-credential/update")
    public PayloadApi<?> update(@RequestBody @Valid SshCredentialUpdateDto updateDto,
                                HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        sshCredentialUtil.updateValidation(headers, updateDto);
        SshCredential entity = sshCredentialUtil.buildUpdateEntity(headers, updateDto);
        UUID id = sshCredentialService.save(headers, entity);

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

    @DeleteMapping("/v1/ssh-credential/delete")
    public PayloadApi<?> delete(@RequestBody @Valid SshCredentialDetailFilterDto filterDto,
                                HttpServletRequest request) {
        Headers headers = headerUtil.initHeader(request);
        sshCredentialService.delete(headers, filterDto.id());
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message(msgLocaleUtil.setMessage(request, "SUCCESSFUL"))
                .error(null)
                .payload(Map.of("id", filterDto.id()))
                .build();
    }
}
