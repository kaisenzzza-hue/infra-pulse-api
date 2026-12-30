package com.backend.innfrapulseapi.feature.alertWebhook.controller;

import com.backend.innfrapulseapi.base.PayloadApi;
import com.backend.innfrapulseapi.feature.alertWebhook.model.AlertmanagerWebhookDto;
import com.backend.innfrapulseapi.feature.alertWebhook.service.AlertWebhookService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/rest/open")
public class AlertWebhookController {

    private final AlertWebhookService alertWebhookService;

    @Value("${monitoring.alertmanager.webhook-secret:}")
    private String webhookSecret;

    @PostMapping("/v1/alertmanager/webhook")
    public PayloadApi<?> receiveAlertmanagerWebhook(
            @RequestHeader(value = "X-Webhook-Secret", required = false) String providedSecret,
            @RequestBody AlertmanagerWebhookDto payload) {
        if (StringUtils.isNotBlank(webhookSecret) && !webhookSecret.equals(providedSecret)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid webhook secret");
        }
        Map<String, Object> result = alertWebhookService.processWebhook(payload);
        return PayloadApi.builder()
                .success(true)
                .code(200)
                .message("Webhook processed")
                .error(null)
                .payload(result)
                .build();
    }
}
