package com.backend.innfrapulseapi.feature.alertWebhook.service;

import com.backend.innfrapulseapi.feature.alertWebhook.model.AlertmanagerWebhookDto;

import java.util.Map;

public interface AlertWebhookService {

    Map<String, Object> processWebhook(AlertmanagerWebhookDto payload);
}
