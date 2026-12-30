package com.backend.innfrapulseapi.metrics;

import com.backend.innfrapulseapi.collector.model.CalculatedHostMetrics;
import com.backend.innfrapulseapi.feature.server.model.Server;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tags;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

@Component
@RequiredArgsConstructor
public class PrometheusMetricsRegistry {

    private final MeterRegistry meterRegistry;
    private final Map<UUID, ServerGaugeHolder> holders = new ConcurrentHashMap<>();

    public void updateServerMetrics(Server server, CalculatedHostMetrics metrics, boolean success) {
        ServerGaugeHolder holder = holders.computeIfAbsent(server.getId(), id -> registerServerGauges(server));
        holder.collectionSuccess.set(success ? 1.0 : 0.0);
        holder.collectionIntervalSeconds.set(server.getCollectionIntervalSeconds() != null ? server.getCollectionIntervalSeconds().doubleValue() : 60.0);

        if (success && metrics != null) {
            holder.lastSuccessTimestampSeconds.set((double) metrics.collectedAt().getEpochSecond());
            if (metrics.cpuUsageRatio() != null) holder.cpuUsageRatio.set(metrics.cpuUsageRatio());
            if (metrics.cpuIowaitRatio() != null) holder.cpuIowaitRatio.set(metrics.cpuIowaitRatio());
            holder.memoryUsageRatio.set(metrics.memoryUsageRatio());
            holder.load1.set(metrics.load1());
            holder.uptimeSeconds.set(metrics.uptimeSeconds());
            holder.cpuValid.set(Boolean.TRUE.equals(metrics.validFamilies().get("cpu")) ? 1.0 : 0.0);
            holder.memoryValid.set(Boolean.TRUE.equals(metrics.validFamilies().get("memory")) ? 1.0 : 0.0);
        }
    }

    public void removeServerMetrics(UUID serverId) {
        ServerGaugeHolder holder = holders.remove(serverId);
        if (holder != null) {
            for (Meter m : holder.meters) {
                meterRegistry.remove(m);
            }
        }
    }

    private ServerGaugeHolder registerServerGauges(Server server) {
        ServerGaugeHolder h = new ServerGaugeHolder();
        Tags baseTags = Tags.of(
                "server_id", server.getId().toString(),
                "server_code", server.getServerCode(),
                "environment", server.getEnvironment()
        );

        h.meters.add(Gauge.builder("monitored_server_cpu_usage_ratio", h.cpuUsageRatio, AtomicReference::get).tags(baseTags).register(meterRegistry));
        h.meters.add(Gauge.builder("monitored_server_cpu_iowait_ratio", h.cpuIowaitRatio, AtomicReference::get).tags(baseTags).register(meterRegistry));
        h.meters.add(Gauge.builder("monitored_server_memory_usage_ratio", h.memoryUsageRatio, AtomicReference::get).tags(baseTags).register(meterRegistry));
        h.meters.add(Gauge.builder("monitored_server_load1", h.load1, AtomicReference::get).tags(baseTags).register(meterRegistry));
        h.meters.add(Gauge.builder("monitored_server_uptime_seconds", h.uptimeSeconds, AtomicReference::get).tags(baseTags).register(meterRegistry));
        h.meters.add(Gauge.builder("monitored_server_collection_success", h.collectionSuccess, AtomicReference::get).tags(baseTags).register(meterRegistry));
        h.meters.add(Gauge.builder("monitored_server_last_success_timestamp_seconds", h.lastSuccessTimestampSeconds, AtomicReference::get).tags(baseTags).register(meterRegistry));
        h.meters.add(Gauge.builder("monitored_server_collection_interval_seconds", h.collectionIntervalSeconds, AtomicReference::get).tags(baseTags).register(meterRegistry));
        h.meters.add(Gauge.builder("monitored_server_family_valid", h.cpuValid, AtomicReference::get).tags(baseTags.and("family", "cpu")).register(meterRegistry));
        h.meters.add(Gauge.builder("monitored_server_family_valid", h.memoryValid, AtomicReference::get).tags(baseTags.and("family", "memory")).register(meterRegistry));
        return h;
    }

    private static class ServerGaugeHolder {
        final List<Meter> meters = new ArrayList<>();
        final AtomicReference<Double> cpuUsageRatio = new AtomicReference<>(Double.NaN);
        final AtomicReference<Double> cpuIowaitRatio = new AtomicReference<>(Double.NaN);
        final AtomicReference<Double> memoryUsageRatio = new AtomicReference<>(Double.NaN);
        final AtomicReference<Double> load1 = new AtomicReference<>(Double.NaN);
        final AtomicReference<Double> uptimeSeconds = new AtomicReference<>(Double.NaN);
        final AtomicReference<Double> collectionSuccess = new AtomicReference<>(0.0);
        final AtomicReference<Double> lastSuccessTimestampSeconds = new AtomicReference<>(0.0);
        final AtomicReference<Double> collectionIntervalSeconds = new AtomicReference<>(60.0);
        final AtomicReference<Double> cpuValid = new AtomicReference<>(0.0);
        final AtomicReference<Double> memoryValid = new AtomicReference<>(0.0);
    }
}
