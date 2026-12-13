package ovh.devolaie.lms.api.admin.statistics.scheduler;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ovh.devolaie.lms.api.admin.statistics.service.ApiStatisticsService;
import ovh.devolaie.lms.api.admin.statistics.websocket.WebSocketStatisticsEndpoint;

import java.util.HashMap;
import java.util.Map;

@Component
@Profile("!repoTest")
public class StatisticsScheduler {
    private final ApiStatisticsService statisticsService;
    private final WebSocketStatisticsEndpoint webSocketEndpoint;
    private final ObjectMapper objectMapper;

    public StatisticsScheduler(
            ApiStatisticsService statisticsService,
            WebSocketStatisticsEndpoint webSocketEndpoint,
            ObjectMapper objectMapper
    ) {
        this.statisticsService = statisticsService;
        this.webSocketEndpoint = webSocketEndpoint;
        this.objectMapper = objectMapper;
    }

    @Scheduled(
            fixedRateString = "${statistics.frontend.push.interval: 5000}"
    )
    public void pushStatistics() {
        try {
            Map<String, Object> statisticsData = new HashMap<>();
            statisticsData.put(
                    "timestamp", System.currentTimeMillis()
            );
            statisticsData.put(
                    "current", statisticsService.getCurrentCount()
            );
            statisticsData.put(
                    "aggregated", statisticsService.getAggregatedStatistics()
            );
            statisticsData.put(
                    "snapshots", statisticsService.getSnapshots()
            );

            String json = objectMapper.writeValueAsString(statisticsData);
            webSocketEndpoint.broadcastPush(json);
        } catch (Exception e) {
            System.err.println("Error pushing statistics: " + e.getMessage());
        }
    }
}
