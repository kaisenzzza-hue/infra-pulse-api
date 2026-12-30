package com.backend.innfrapulseapi.collector.model;

import java.time.Instant;
import java.util.Map;

public record CalculatedHostMetrics(
        Instant collectedAt,
        Double cpuUsageRatio,
        Double cpuIowaitRatio,
        double load1,
        double load5,
        double load15,
        double uptimeSeconds,
        double memoryUsageRatio,
        long memoryTotalBytes,
        long memoryAvailableBytes,
        Map<String, Double> filesystemUsageRatios,
        Map<String, Double> diskReadBytesPerSec,
        Map<String, Double> diskWriteBytesPerSec,
        Map<String, Double> networkRxBytesPerSec,
        Map<String, Double> networkTxBytesPerSec,
        Map<String, Boolean> validFamilies
) {
}
