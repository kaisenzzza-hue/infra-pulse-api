package com.backend.innfrapulseapi.feature.alertWebhook.service;

import com.backend.innfrapulseapi.feature.alertWebhook.model.AlertmanagerWebhookDto;
import com.backend.innfrapulseapi.feature.alertWebhook.model.NotificationOutbox;
import com.backend.innfrapulseapi.feature.alertWebhook.repository.NotificationOutboxRepository;
import com.backend.innfrapulseapi.feature.incident.model.Incident;
import com.backend.innfrapulseapi.feature.incident.model.IncidentHistory;
import com.backend.innfrapulseapi.feature.incident.repository.IncidentHistoryRepository;
import com.backend.innfrapulseapi.feature.incident.repository.IncidentRepository;
import com.backend.innfrapulseapi.feature.maintenanceWindow.repository.MaintenanceWindowRepository;
import com.backend.innfrapulseapi.util.UUIDv7Util;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AlertWebhookServiceImpl implements AlertWebhookService {

    private final IncidentRepository incidentRepository;
    private final IncidentHistoryRepository incidentHistoryRepository;
    private final NotificationOutboxRepository outboxRepository;
    private final MaintenanceWindowRepository maintenanceWindowRepository;

    @Transactional
    @Override
    public Map<String, Object> processWebhook(AlertmanagerWebhookDto payload) {
        int opened = 0;
        int updated = 0;
        int resolved = 0;

        if (payload == null || payload.alerts() == null) {
            return Map.of("opened", 0, "updated", 0, "resolved", 0);
        }

        for (AlertmanagerWebhookDto.AlertItem alert : payload.alerts()) {
            String fp = resolveFingerprint(alert);
            String status = alert.status() != null ? alert.status().toLowerCase() : "firing";
            UUID serverId = parseUuid(alert.labels() != null ? alert.labels().get("server_id") : null);
            String severity = normalizeSeverity(alert.labels() != null ? alert.labels().get("severity") : null);
            String title = resolveTitle(alert);
            String description = alert.annotations() != null ? alert.annotations().get("description") : null;

            Incident active = incidentRepository.findActiveByFingerprint(fp);

            if ("firing".equals(status)) {
                if (active == null) {
                    Incident incident = new Incident();
                    incident.setId(UUIDv7Util.generate());
                    incident.setServerId(serverId);
                    incident.setFingerprint(fp);
                    incident.setTitle(title);
                    incident.setDescription(description);
                    incident.setSeverity(severity);
                    incident.setStatus("OPEN");
                    incident.setStartedAt(alert.startsAt() != null ? alert.startsAt() : OffsetDateTime.now());
                    Incident saved = incidentRepository.save(incident);

                    recordHistory(saved.getId(), "OPENED", null, "OPEN", "Triggered by Alertmanager");
                    enqueueIfAllowed(saved.getId(), serverId, fp + ":OPENED:" + saved.getVersion());
                    opened++;
                } else {
                    if (!severity.equals(active.getSeverity())) {
                        String oldSev = active.getSeverity();
                        active.setSeverity(severity);
                        Incident saved = incidentRepository.save(active);
                        recordHistory(saved.getId(), "SEVERITY_CHANGED", saved.getStatus(), saved.getStatus(),
                                "Severity changed from " + oldSev + " to " + severity);
                        enqueueIfAllowed(saved.getId(), serverId, fp + ":ESCALATED:" + saved.getVersion());
                    }
                    updated++;
                }
            } else if ("resolved".equals(status) && active != null) {
                if (alert.endsAt() != null && active.getStartedAt() != null && alert.endsAt().isBefore(active.getStartedAt())) {
                    continue;
                }
                String oldStatus = active.getStatus();
                active.setStatus("RESOLVED");
                active.setResolvedAt(alert.endsAt() != null ? alert.endsAt() : OffsetDateTime.now());
                active.setResolvedBy("alertmanager");
                Incident saved = incidentRepository.save(active);

                recordHistory(saved.getId(), "RESOLVED", oldStatus, "RESOLVED", "Resolved by Alertmanager");
                enqueueIfAllowed(saved.getId(), serverId, fp + ":RESOLVED:" + saved.getVersion());
                resolved++;
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("opened", opened);
        result.put("updated", updated);
        result.put("resolved", resolved);
        return result;
    }

    private void enqueueIfAllowed(UUID incidentId, UUID serverId, String eventKey) {
        if (serverId != null && maintenanceWindowRepository.isServerInMaintenance(serverId)) {
            return;
        }
        if (outboxRepository.existsByEventKey(eventKey)) {
            return;
        }
        NotificationOutbox outbox = new NotificationOutbox();
        outbox.setIncidentId(incidentId);
        outbox.setEventKey(eventKey);
        outbox.setChannel("TELEGRAM");
        outbox.setState("PENDING");
        outbox.setNextAttemptAt(OffsetDateTime.now());
        outboxRepository.save(outbox);
    }

    private void recordHistory(UUID incidentId, String action, String oldStatus, String newStatus, String note) {
        IncidentHistory h = new IncidentHistory();
        h.setIncidentId(incidentId);
        h.setAction(action);
        h.setOldStatus(oldStatus);
        h.setNewStatus(newStatus);
        h.setNote(note);
        h.setActor("alertmanager");
        incidentHistoryRepository.save(h);
    }

    private String resolveFingerprint(AlertmanagerWebhookDto.AlertItem alert) {
        if (StringUtils.isNotBlank(alert.fingerprint())) {
            return alert.fingerprint().trim();
        }
        String serverId = alert.labels() != null ? alert.labels().getOrDefault("server_id", "platform") : "platform";
        String alertName = alert.labels() != null ? alert.labels().getOrDefault("alertname", "unknown") : "unknown";
        return serverId + ":" + alertName;
    }

    private String resolveTitle(AlertmanagerWebhookDto.AlertItem alert) {
        if (alert.annotations() != null && StringUtils.isNotBlank(alert.annotations().get("summary"))) {
            return alert.annotations().get("summary");
        }
        if (alert.labels() != null && StringUtils.isNotBlank(alert.labels().get("alertname"))) {
            return alert.labels().get("alertname");
        }
        return "Monitoring Alert";
    }

    private String normalizeSeverity(String raw) {
        if (raw == null) return "WARNING";
        return switch (raw.trim().toUpperCase()) {
            case "CRITICAL" -> "CRITICAL";
            case "INFO" -> "INFO";
            default -> "WARNING";
        };
    }

    private UUID parseUuid(String raw) {
        if (StringUtils.isBlank(raw)) return null;
        try {
            return UUID.fromString(raw.trim());
        } catch (Exception e) {
            return null;
        }
    }
}
