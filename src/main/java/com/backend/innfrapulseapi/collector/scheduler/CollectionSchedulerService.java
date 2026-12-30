package com.backend.innfrapulseapi.collector.scheduler;

import com.backend.innfrapulseapi.collector.calculation.MetricsCalculator;
import com.backend.innfrapulseapi.collector.model.*;
import com.backend.innfrapulseapi.collector.parser.LinuxProcMetricParser;
import com.backend.innfrapulseapi.collector.repository.CollectionHistoryRepository;
import com.backend.innfrapulseapi.collector.ssh.RemoteCommandExecutor;
import com.backend.innfrapulseapi.feature.server.model.Server;
import com.backend.innfrapulseapi.feature.server.repository.ServerRepository;
import com.backend.innfrapulseapi.metrics.LatestMetricsCache;
import com.backend.innfrapulseapi.metrics.PrometheusMetricsRegistry;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Service
@RequiredArgsConstructor
public class CollectionSchedulerService {

    private final ServerRepository serverRepository;
    private final CollectionHistoryRepository collectionHistoryRepository;
    private final RemoteCommandExecutor remoteCommandExecutor;
    private final LinuxProcMetricParser parser;
    private final MetricsCalculator calculator;
    private final LatestMetricsCache metricsCache;
    private final PrometheusMetricsRegistry prometheusMetricsRegistry;

    @Value("${monitoring.collection.enabled:true}")
    private boolean collectionEnabled;

    @Value("${monitoring.collection.max-concurrent:10}")
    private int maxConcurrent;

    @Value("${monitoring.collection.queue-capacity:100}")
    private int queueCapacity;

    private ThreadPoolExecutor executor;
    private final Map<UUID, AtomicBoolean> serverLocks = new ConcurrentHashMap<>();

    @PostConstruct
    void init() {
        executor = new ThreadPoolExecutor(
                Math.min(5, maxConcurrent),
                maxConcurrent,
                60L,
                TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(queueCapacity),
                new ThreadPoolExecutor.DiscardPolicy()
        );
    }

    @PreDestroy
    void shutdown() {
        if (executor != null) {
            executor.shutdownNow();
        }
    }

    @Scheduled(fixedDelayString = "${monitoring.collection.interval-ms:60000}", initialDelayString = "${monitoring.collection.initial-delay-ms:10000}")
    public void scheduleAllEnabled() {
        if (!collectionEnabled) {
            return;
        }
        List<Server> servers = serverRepository.findAllEnabled();
        for (Server server : servers) {
            submitCollection(server);
        }
    }

    public boolean submitCollection(Server server) {
        AtomicBoolean lock = serverLocks.computeIfAbsent(server.getId(), id -> new AtomicBoolean(false));
        if (!lock.compareAndSet(false, true)) {
            return false;
        }
        try {
            executor.submit(() -> {
                try {
                    collectServer(server);
                } finally {
                    lock.set(false);
                }
            });
            return true;
        } catch (Exception e) {
            lock.set(false);
            log.warn("Failed to submit collection task for server {}: {}", server.getServerCode(), e.getMessage());
            return false;
        }
    }

    public Map<String, Object> testConnection(Server server) {
        CommandResult result = remoteCommandExecutor.execute(server, CollectionCommand.TEST_CONNECTION);
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("serverId", server.getId());
        response.put("reachable", result.exitCode() != null && result.exitCode() == 0);
        response.put("exitCode", result.exitCode());
        response.put("durationMs", result.durationMillis());
        response.put("output", result.stdout());
        response.put("error", result.stderr());
        return response;
    }

    private void collectServer(Server server) {
        OffsetDateTime startedAt = OffsetDateTime.now();
        CommandResult result = remoteCommandExecutor.execute(server, CollectionCommand.HOST_BUNDLE);
        OffsetDateTime finishedAt = OffsetDateTime.now();

        CollectionHistory history = new CollectionHistory();
        history.setServerId(server.getId());
        history.setCollectionStartedAt(startedAt);
        history.setCollectedAt(finishedAt);
        history.setDurationMs((int) result.durationMillis());

        if (result.exitCode() != null && result.exitCode() == 0 && result.stdout() != null && !result.stdout().isBlank()) {
            ParsedHostMetrics raw = parser.parse(result.stdout());
            ParsedHostMetrics prev = metricsCache.getPreviousRaw(server.getId());
            CalculatedHostMetrics calculated = calculator.calculate(raw, prev);
            metricsCache.putRaw(server.getId(), raw);
            metricsCache.putLatest(server.getId(), calculated);

            boolean allCoreValid = Boolean.TRUE.equals(calculated.validFamilies().get("cpu"))
                    && Boolean.TRUE.equals(calculated.validFamilies().get("memory"))
                    && Boolean.TRUE.equals(calculated.validFamilies().get("uptime"));

            history.setSuccess(allCoreValid);
            history.setPartialSuccess(!allCoreValid);
            if (!allCoreValid) {
                Map<String, Object> failed = new LinkedHashMap<>();
                calculated.validFamilies().forEach((k, v) -> {
                    if (Boolean.FALSE.equals(v)) failed.put(k, false);
                });
                history.setFailedMetricFamilies(failed);
            }

            prometheusMetricsRegistry.updateServerMetrics(server, calculated, allCoreValid);

            server.setLastSeenAt(finishedAt);
            server.setLastCollectionAt(finishedAt);
            if (allCoreValid) {
                server.setLastSuccessAt(finishedAt);
                server.setStatus("HEALTHY");
            } else {
                server.setStatus("DEGRADED");
            }
            serverRepository.save(server);
        } else {
            history.setSuccess(false);
            history.setPartialSuccess(false);
            history.setErrorCode("SSH_EXECUTION_FAILED");
            history.setErrorMessage(result.stderr());
            prometheusMetricsRegistry.updateServerMetrics(server, null, false);

            server.setLastCollectionAt(finishedAt);
            server.setStatus("UNREACHABLE");
            serverRepository.save(server);
        }

        collectionHistoryRepository.save(history);
    }
}
