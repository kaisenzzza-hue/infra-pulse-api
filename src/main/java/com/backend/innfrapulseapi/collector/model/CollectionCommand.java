package com.backend.innfrapulseapi.collector.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Fixed allowlist of read-only Linux inspection commands.
 */
@Getter
@RequiredArgsConstructor
public enum CollectionCommand {

    HOST_BUNDLE(
            "echo '===BOOT_ID===' && cat /proc/sys/kernel/random/boot_id 2>/dev/null || true; " +
            "echo '===UPTIME===' && cat /proc/uptime; " +
            "echo '===LOADAVG===' && cat /proc/loadavg; " +
            "echo '===STAT===' && cat /proc/stat; " +
            "echo '===MEMINFO===' && cat /proc/meminfo; " +
            "echo '===DISKSTATS===' && cat /proc/diskstats; " +
            "echo '===NETDEV===' && cat /proc/net/dev; " +
            "echo '===DF===' && df -P -k -x proc -x sysfs -x tmpfs -x devtmpfs 2>/dev/null || df -P -k"
    ),
    TEST_CONNECTION("uname -a && cat /proc/uptime");

    private final String shellCommand;
}
