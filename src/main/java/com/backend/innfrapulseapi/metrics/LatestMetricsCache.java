package com.backend.innfrapulseapi.metrics;

import com.backend.innfrapulseapi.collector.model.CalculatedHostMetrics;
import com.backend.innfrapulseapi.collector.model.ParsedHostMetrics;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class LatestMetricsCache {

    private final Map<UUID, ParsedHostMetrics> previousRaw = new ConcurrentHashMap<>();
    private final Map<UUID, CalculatedHostMetrics> latestCalculated = new ConcurrentHashMap<>();

    public ParsedHostMetrics getPreviousRaw(UUID serverId) {
        return previousRaw.get(serverId);
    }

    public void putRaw(UUID serverId, ParsedHostMetrics raw) {
        previousRaw.put(serverId, raw);
    }

    public CalculatedHostMetrics getLatest(UUID serverId) {
        return latestCalculated.get(serverId);
    }

    public void putLatest(UUID serverId, CalculatedHostMetrics metrics) {
        latestCalculated.put(serverId, metrics);
    }

    public void evict(UUID serverId) {
        previousRaw.remove(serverId);
        latestCalculated.remove(serverId);
    }
}
