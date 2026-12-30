package com.backend.innfrapulseapi.collector.calculation;

import com.backend.innfrapulseapi.collector.model.CalculatedHostMetrics;
import com.backend.innfrapulseapi.collector.model.ParsedHostMetrics;
import com.backend.innfrapulseapi.collector.model.ParsedHostMetrics.*;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class MetricsCalculator {

    private static final long SECTOR_BYTES = 512L;

    public CalculatedHostMetrics calculate(ParsedHostMetrics current, ParsedHostMetrics previous) {
        Map<String, Boolean> valid = new LinkedHashMap<>(current.parsedFamilies());
        boolean sameBoot = previous != null
                && (current.bootId().isEmpty() || current.bootId().equals(previous.bootId()))
                && current.uptimeSeconds() >= previous.uptimeSeconds();

        double elapsedSec = (previous != null)
                ? (current.monotonicNanos() - previous.monotonicNanos()) / 1_000_000_000.0
                : 0.0;

        Double cpuRatio = null;
        Double iowaitRatio = null;
        if (sameBoot && Boolean.TRUE.equals(valid.get("cpu")) && Boolean.TRUE.equals(previous.parsedFamilies().get("cpu"))) {
            long deltaTotal = current.cpuTotalTicks() - previous.cpuTotalTicks();
            long deltaIdle = current.cpuIdleTicks() - previous.cpuIdleTicks();
            long deltaIowait = current.cpuIowaitTicks() - previous.cpuIowaitTicks();
            if (deltaTotal > 0 && deltaIdle >= 0) {
                cpuRatio = clamp01(1.0 - ((double) deltaIdle / deltaTotal));
                iowaitRatio = clamp01((double) deltaIowait / deltaTotal);
            }
        }

        double memoryRatio = current.memoryTotalBytes() > 0
                ? clamp01((double) (current.memoryTotalBytes() - current.memoryAvailableBytes()) / current.memoryTotalBytes())
                : 0.0;

        Map<String, Double> fsRatios = new LinkedHashMap<>();
        for (FilesystemSample fs : current.filesystems().values()) {
            long denom = fs.usedBytes() + fs.availableBytes();
            if (denom > 0) {
                fsRatios.put(fs.mountPoint(), clamp01((double) fs.usedBytes() / denom));
            }
        }

        Map<String, Double> diskReadBps = new LinkedHashMap<>();
        Map<String, Double> diskWriteBps = new LinkedHashMap<>();
        if (sameBoot && elapsedSec > 0) {
            for (DiskSample d : current.disks().values()) {
                DiskSample prev = previous.disks().get(d.device());
                if (prev != null && d.sectorsRead() >= prev.sectorsRead() && d.sectorsWritten() >= prev.sectorsWritten()) {
                    diskReadBps.put(d.device(), ((d.sectorsRead() - prev.sectorsRead()) * SECTOR_BYTES) / elapsedSec);
                    diskWriteBps.put(d.device(), ((d.sectorsWritten() - prev.sectorsWritten()) * SECTOR_BYTES) / elapsedSec);
                }
            }
        }

        Map<String, Double> netRxBps = new LinkedHashMap<>();
        Map<String, Double> netTxBps = new LinkedHashMap<>();
        if (sameBoot && elapsedSec > 0) {
            for (NetworkSample n : current.networks().values()) {
                NetworkSample prev = previous.networks().get(n.iface());
                if (prev != null && n.rxBytes() >= prev.rxBytes() && n.txBytes() >= prev.txBytes()) {
                    netRxBps.put(n.iface(), (n.rxBytes() - prev.rxBytes()) / elapsedSec);
                    netTxBps.put(n.iface(), (n.txBytes() - prev.txBytes()) / elapsedSec);
                }
            }
        }

        return new CalculatedHostMetrics(
                Instant.now(),
                cpuRatio,
                iowaitRatio,
                current.load1(),
                current.load5(),
                current.load15(),
                current.uptimeSeconds(),
                memoryRatio,
                current.memoryTotalBytes(),
                current.memoryAvailableBytes(),
                fsRatios,
                diskReadBps,
                diskWriteBps,
                netRxBps,
                netTxBps,
                valid
        );
    }

    private double clamp01(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }
}
