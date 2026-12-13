package ovh.devolaie.lms.api.admin.statistics.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import ovh.devolaie.lms.api.admin.statistics.util.StatisticsSnapshot;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class ApiStatisticsService {
    private final Map<String, AtomicLong> currentCounts = new ConcurrentHashMap<>();

    private final List<StatisticsSnapshot> snapshots = Collections.synchronizedList(new ArrayList<>());

    @Value("${statistics.retention.seconds:1}")
    private int retentionSeconds;

    public void increment(String endpoint, String method) {
        String key = method + " " + endpoint;
        currentCounts.computeIfAbsent(
                key,
                k -> new AtomicLong(0)
        ).incrementAndGet();
    }

    @Scheduled(
            fixedRateString = "${statistics.snapshot.interval:10000}"
    )
    public void takeSnapshot() {
        if (currentCounts.isEmpty()) {
            return;
        }

        Map<String, Long> snapshotData = new HashMap<>();
        currentCounts.forEach((key, value) -> {
            long count = value.getAndSet(0);
            if (count > 0) {
                snapshotData.put(key, count);
            }
        });

        if (!snapshotData.isEmpty()) {
            StatisticsSnapshot snapshot =
                    new StatisticsSnapshot(Instant.now(), snapshotData);
            snapshots.add(snapshot);

            cleanOldSnapshots();
        }
    }

    private void cleanOldSnapshots() {
        Instant cutoff = Instant.now().minus(retentionSeconds, ChronoUnit.SECONDS);
        snapshots.removeIf(snapshot -> snapshot.timestamp().isBefore(cutoff));
    }

    public List<StatisticsSnapshot> getSnapshots() {
        return new ArrayList<>(snapshots);
    }

    public Map<String, Long> getAggregatedStatistics() {
        Map<String, Long> aggregated = new HashMap<>();

        synchronized (snapshots) {
            for (StatisticsSnapshot snapshot : snapshots) {
                snapshot.data().forEach((key, value) ->
                        aggregated.merge(key, value, Long::sum)
                );
            }
        }

        return aggregated;
    }

    public Map<String, Long> getCurrentCount() {
        Map<String, Long> current = new HashMap<>();
        currentCounts.forEach((key, value) -> current.put(key, value.get()));
        return current;
    }

    public void clear() {
        currentCounts.clear();
        snapshots.clear();
    }

    public void triggerCleanup() {
        cleanOldSnapshots();
    }
}
