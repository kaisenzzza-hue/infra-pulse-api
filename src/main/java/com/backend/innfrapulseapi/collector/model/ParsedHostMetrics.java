package com.backend.innfrapulseapi.collector.model;

import java.util.Map;

public record ParsedHostMetrics(
        String bootId,
        long monotonicNanos,
        double uptimeSeconds,
        double load1,
        double load5,
        double load15,
        long cpuTotalTicks,
        long cpuIdleTicks,
        long cpuIowaitTicks,
        long memoryTotalBytes,
        long memoryAvailableBytes,
        Map<String, FilesystemSample> filesystems,
        Map<String, DiskSample> disks,
        Map<String, NetworkSample> networks,
        Map<String, Boolean> parsedFamilies
) {
    public record FilesystemSample(String mountPoint, long totalBytes, long usedBytes, long availableBytes) {}
    public record DiskSample(String device, long sectorsRead, long sectorsWritten, long readOps, long writeOps) {}
    public record NetworkSample(String iface, long rxBytes, long txBytes, long rxErrors, long txErrors) {}
}
