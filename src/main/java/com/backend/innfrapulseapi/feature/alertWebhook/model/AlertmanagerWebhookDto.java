package com.backend.innfrapulseapi.feature.alertWebhook.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AlertmanagerWebhookDto(
        String status,
        String groupKey,
        List<AlertItem> alerts
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AlertItem(
            String status,
            String fingerprint,
            Map<String, String> labels,
            Map<String, String> annotations,
            OffsetDateTime startsAt,
            OffsetDateTime endsAt
    ) {
    }
}
