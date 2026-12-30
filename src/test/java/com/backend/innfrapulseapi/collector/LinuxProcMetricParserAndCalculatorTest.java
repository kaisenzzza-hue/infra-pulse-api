package com.backend.innfrapulseapi.collector;

import com.backend.innfrapulseapi.collector.calculation.MetricsCalculator;
import com.backend.innfrapulseapi.collector.model.CalculatedHostMetrics;
import com.backend.innfrapulseapi.collector.model.ParsedHostMetrics;
import com.backend.innfrapulseapi.collector.parser.LinuxProcMetricParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LinuxProcMetricParserAndCalculatorTest {

    private final LinuxProcMetricParser parser = new LinuxProcMetricParser();
    private final MetricsCalculator calculator = new MetricsCalculator();

    @Test
    void parsesProcBundleAndCalculatesRatesBetweenTwoSamples() {
        String sample1 = """
                ===BOOT_ID===
                boot-1234
                ===UPTIME===
                100.00 350.00
                ===LOADAVG===
                0.50 0.40 0.30 1/100 1234
                ===STAT===
                cpu  1000 0 500 8000 500 0 0 0 0 0
                ===MEMINFO===
                MemTotal:       1000000 kB
                MemAvailable:    250000 kB
                ===DISKSTATS===
                8 0 sda 100 0 2000 10 50 0 1000 5 0 0 15
                ===NETDEV===
                Inter-|   Receive |  Transmit
                 face |bytes    packets errs drop fifo frame compressed multicast|bytes    packets errs drop fifo colls carrier compressed
                    lo: 1000 10 0 0 0 0 0 0 1000 10 0 0 0 0 0 0
                  eth0: 10000 100 0 0 0 0 0 0 20000 100 0 0 0 0 0 0
                ===DF===
                Filesystem 1024-blocks Used Available Capacity Mounted on
                /dev/sda1 100000 40000 60000 40% /
                """;

        String sample2 = """
                ===BOOT_ID===
                boot-1234
                ===UPTIME===
                160.00 500.00
                ===LOADAVG===
                0.75 0.50 0.35 1/100 1235
                ===STAT===
                cpu  1500 0 1000 8900 600 0 0 0 0 0
                ===MEMINFO===
                MemTotal:       1000000 kB
                MemAvailable:    250000 kB
                ===DISKSTATS===
                8 0 sda 110 0 2200 10 60 0 1200 5 0 0 15
                ===NETDEV===
                Inter-|   Receive |  Transmit
                 face |bytes    packets errs drop fifo frame compressed multicast|bytes    packets errs drop fifo colls carrier compressed
                    lo: 1000 10 0 0 0 0 0 0 1000 10 0 0 0 0 0 0
                  eth0: 70000 200 0 0 0 0 0 0 80000 200 0 0 0 0 0 0
                ===DF===
                Filesystem 1024-blocks Used Available Capacity Mounted on
                /dev/sda1 100000 40000 60000 40% /
                """;

        ParsedHostMetrics p1 = parser.parse(sample1);
        ParsedHostMetrics p2 = parser.parse(sample2);

        CalculatedHostMetrics first = calculator.calculate(p1, null);
        assertNull(first.cpuUsageRatio(), "First sample has no previous baseline for CPU rate");
        assertEquals(0.75, first.memoryUsageRatio(), 0.0001);
        assertEquals(0.40, first.filesystemUsageRatios().get("/"), 0.0001);

        CalculatedHostMetrics second = calculator.calculate(p2, p1);
        assertNotNull(second.cpuUsageRatio());
        // deltaTotal = 500 + 500 + 900 + 100 = 2000; deltaIdle = 900 + 100 = 1000 => 0.50
        assertEquals(0.50, second.cpuUsageRatio(), 0.0001);
        assertEquals(0.05, second.cpuIowaitRatio(), 0.0001);
        assertTrue(second.diskReadBytesPerSec().containsKey("sda"));
        assertTrue(second.networkRxBytesPerSec().containsKey("eth0"));
        assertFalse(second.networkRxBytesPerSec().containsKey("lo"));
    }

    @Test
    void resetsCpuRateWhenBootIdChanges() {
        ParsedHostMetrics p1 = parser.parse("""
                ===BOOT_ID===
                boot-1
                ===UPTIME===
                100.0 100.0
                ===STAT===
                cpu  1000 0 500 8000 500 0 0 0 0 0
                ===MEMINFO===
                MemTotal: 1000 kB
                MemAvailable: 500 kB
                """);

        ParsedHostMetrics p2 = parser.parse("""
                ===BOOT_ID===
                boot-2
                ===UPTIME===
                10.0 10.0
                ===STAT===
                cpu  100 0 50 800 50 0 0 0 0 0
                ===MEMINFO===
                MemTotal: 1000 kB
                MemAvailable: 500 kB
                """);

        CalculatedHostMetrics afterReboot = calculator.calculate(p2, p1);
        assertNull(afterReboot.cpuUsageRatio(), "CPU rate must be omitted on boot_id change");
    }
}
