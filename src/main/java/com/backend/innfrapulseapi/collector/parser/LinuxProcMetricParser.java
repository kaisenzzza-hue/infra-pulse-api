package com.backend.innfrapulseapi.collector.parser;

import com.backend.innfrapulseapi.collector.model.ParsedHostMetrics;
import com.backend.innfrapulseapi.collector.model.ParsedHostMetrics.*;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class LinuxProcMetricParser {

    public ParsedHostMetrics parse(String stdout) {
        Map<String, String> sections = splitSections(stdout);
        Map<String, Boolean> valid = new LinkedHashMap<>();

        String bootId = sections.getOrDefault("BOOT_ID", "").trim();

        double uptimeSeconds = 0.0;
        try {
            String[] parts = sections.getOrDefault("UPTIME", "").trim().split("\\s+");
            if (parts.length >= 1 && !parts[0].isEmpty()) {
                uptimeSeconds = Double.parseDouble(parts[0]);
                valid.put("uptime", true);
            } else {
                valid.put("uptime", false);
            }
        } catch (Exception e) {
            valid.put("uptime", false);
        }

        double load1 = 0, load5 = 0, load15 = 0;
        try {
            String[] parts = sections.getOrDefault("LOADAVG", "").trim().split("\\s+");
            if (parts.length >= 3) {
                load1 = Double.parseDouble(parts[0]);
                load5 = Double.parseDouble(parts[1]);
                load15 = Double.parseDouble(parts[2]);
            }
        } catch (Exception ignored) { }

        long cpuTotal = 0, cpuIdle = 0, cpuIowait = 0;
        try {
            for (String line : sections.getOrDefault("STAT", "").split("\\R")) {
                if (line.startsWith("cpu ")) {
                    String[] parts = line.trim().split("\\s+");
                    // user nice system idle iowait irq softirq steal
                    long user = parseLong(parts, 1);
                    long nice = parseLong(parts, 2);
                    long system = parseLong(parts, 3);
                    long idle = parseLong(parts, 4);
                    long iowait = parseLong(parts, 5);
                    long irq = parseLong(parts, 6);
                    long softirq = parseLong(parts, 7);
                    long steal = parseLong(parts, 8);
                    cpuTotal = user + nice + system + idle + iowait + irq + softirq + steal;
                    cpuIdle = idle + iowait;
                    cpuIowait = iowait;
                    valid.put("cpu", true);
                    break;
                }
            }
            valid.putIfAbsent("cpu", false);
        } catch (Exception e) {
            valid.put("cpu", false);
        }

        long memTotal = 0, memAvail = 0;
        try {
            for (String line : sections.getOrDefault("MEMINFO", "").split("\\R")) {
                if (line.startsWith("MemTotal:")) {
                    memTotal = parseKbLineToBytes(line);
                } else if (line.startsWith("MemAvailable:")) {
                    memAvail = parseKbLineToBytes(line);
                }
            }
            valid.put("memory", memTotal > 0);
        } catch (Exception e) {
            valid.put("memory", false);
        }

        Map<String, FilesystemSample> filesystems = new LinkedHashMap<>();
        try {
            String[] lines = sections.getOrDefault("DF", "").split("\\R");
            for (int i = 1; i < lines.length; i++) {
                String line = lines[i].trim();
                if (line.isEmpty()) continue;
                String[] parts = line.split("\\s+");
                if (parts.length >= 6) {
                    long totalKb = Long.parseLong(parts[1]);
                    long usedKb = Long.parseLong(parts[2]);
                    long availKb = Long.parseLong(parts[3]);
                    String mount = parts[5];
                    if (totalKb > 0) {
                        filesystems.put(mount, new FilesystemSample(mount, totalKb * 1024, usedKb * 1024, availKb * 1024));
                    }
                }
            }
            valid.put("filesystem", !filesystems.isEmpty());
        } catch (Exception e) {
            valid.put("filesystem", false);
        }

        Map<String, DiskSample> disks = new LinkedHashMap<>();
        try {
            for (String line : sections.getOrDefault("DISKSTATS", "").split("\\R")) {
                String[] parts = line.trim().split("\\s+");
                if (parts.length >= 14) {
                    String dev = parts[2];
                    if (dev.startsWith("loop") || dev.startsWith("ram")) continue;
                    long readOps = Long.parseLong(parts[3]);
                    long sectorsRead = Long.parseLong(parts[5]);
                    long writeOps = Long.parseLong(parts[7]);
                    long sectorsWritten = Long.parseLong(parts[9]);
                    disks.put(dev, new DiskSample(dev, sectorsRead, sectorsWritten, readOps, writeOps));
                }
            }
            valid.put("disk", true);
        } catch (Exception e) {
            valid.put("disk", false);
        }

        Map<String, NetworkSample> networks = new LinkedHashMap<>();
        try {
            String[] lines = sections.getOrDefault("NETDEV", "").split("\\R");
            for (int i = 2; i < lines.length; i++) {
                String line = lines[i].trim();
                int colon = line.indexOf(':');
                if (colon <= 0) continue;
                String iface = line.substring(0, colon).trim();
                if ("lo".equals(iface)) continue;
                String[] parts = line.substring(colon + 1).trim().split("\\s+");
                if (parts.length >= 11) {
                    long rxBytes = Long.parseLong(parts[0]);
                    long rxErrors = Long.parseLong(parts[2]);
                    long txBytes = Long.parseLong(parts[8]);
                    long txErrors = Long.parseLong(parts[10]);
                    networks.put(iface, new NetworkSample(iface, rxBytes, txBytes, rxErrors, txErrors));
                }
            }
            valid.put("network", true);
        } catch (Exception e) {
            valid.put("network", false);
        }

        return new ParsedHostMetrics(
                bootId, System.nanoTime(), uptimeSeconds,
                load1, load5, load15,
                cpuTotal, cpuIdle, cpuIowait,
                memTotal, memAvail,
                filesystems, disks, networks, valid
        );
    }

    private Map<String, String> splitSections(String stdout) {
        Map<String, String> map = new LinkedHashMap<>();
        if (stdout == null) return map;
        String currentKey = null;
        StringBuilder sb = new StringBuilder();
        for (String line : stdout.split("\\R")) {
            if (line.startsWith("===") && line.endsWith("===")) {
                if (currentKey != null) {
                    map.put(currentKey, sb.toString());
                }
                currentKey = line.substring(3, line.length() - 3);
                sb.setLength(0);
            } else if (currentKey != null) {
                sb.append(line).append('\n');
            }
        }
        if (currentKey != null) {
            map.put(currentKey, sb.toString());
        }
        return map;
    }

    private long parseLong(String[] parts, int idx) {
        return idx < parts.length ? Long.parseLong(parts[idx]) : 0L;
    }

    private long parseKbLineToBytes(String line) {
        String[] parts = line.trim().split("\\s+");
        return parts.length >= 2 ? Long.parseLong(parts[1]) * 1024L : 0L;
    }
}
