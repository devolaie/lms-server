package ovh.devolaie.lms.api.admin.statistics.util;

import java.time.Instant;
import java.util.Map;

public record StatisticsSnapshot(
        Instant timestamp,
        Map<String, Long> data
) {
}
