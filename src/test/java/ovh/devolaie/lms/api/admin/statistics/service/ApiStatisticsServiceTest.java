package ovh.devolaie.lms.api.admin.statistics.service;

import com.google.firebase.auth.FirebaseAuth;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import ovh.devolaie.lms.api.admin.statistics.util.StatisticsSnapshot;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@TestPropertySource(
        locations = "classpath:application-test.properties"
)
public class ApiStatisticsServiceTest {
    @Autowired
    private ApiStatisticsService statisticsService;

    @MockitoBean
    private FirebaseAuth firebaseAuth;

    @BeforeEach
    void setup() {
        statisticsService.clear();
    }

    @Test
    void testIncrement() {
        statisticsService.increment("/api/v1/users", "GET");
        statisticsService.increment("/api/v1/users", "GET");
        statisticsService.increment("/api/v1/users", "POST");

        Map<String, Long> current = statisticsService.getCurrentCount();

        assertEquals(2L, current.get("GET /api/v1/users"));
        assertEquals(1L, current.get("POST /api/v1/users"));
    }

    @Test
    void testSnapshotCreation() throws InterruptedException {
        statisticsService.increment("/api/v1/test", "GET");
        statisticsService.increment("/api/v1/test", "GET");

        statisticsService.takeSnapshot();

        List<StatisticsSnapshot> snapshots = statisticsService.getSnapshots();
        assertEquals(1, snapshots.size());
        assertEquals(2L, snapshots.get(0).data().get("GET /api/v1/test"));

        Map<String, Long> current = statisticsService.getCurrentCount();
        assertEquals(0L, current.getOrDefault("GET /api/v1/test", 0L));
    }

    @Test
    void testAggregatedStatistics() {
        statisticsService.increment("/api/v1/test", "GET");
        statisticsService.increment("/api/v1/test", "GET");
        statisticsService.takeSnapshot();

        statisticsService.increment("/api/v1/test", "GET");
        statisticsService.increment("/api/v1/test", "POST");
        statisticsService.takeSnapshot();

        Map<String, Long> aggregated = statisticsService.getAggregatedStatistics();
        assertEquals(3L, aggregated.get("GET /api/v1/test"));
        assertEquals(1L, aggregated.get("POST /api/v1/test"));
    }

    @Test
    void testRetentionCleanup() throws InterruptedException {
        statisticsService.increment("/api/v1/old", "GET");
        statisticsService.takeSnapshot();
        assertEquals(1, statisticsService.getSnapshots().size());

        Thread.sleep(6000);

        statisticsService.increment("/api/v1/new", "POST");
        statisticsService.takeSnapshot();

        List<StatisticsSnapshot> snapshots = statisticsService.getSnapshots();
        assertEquals(1, snapshots.size());
        assertEquals(1L, snapshots.get(0).data().get("POST /api/v1/new"));
        assertNull(snapshots.get(0).data().get("GET /api/v1/old"));
    }

    @Test
    void testEmptySnapshotNotCreated() {
        statisticsService.takeSnapshot();
        assertEquals(0, statisticsService.getSnapshots().size());
    }

    @Test
    void testClear() {
        statisticsService.increment("/api/v1/test", "GET");
        statisticsService.takeSnapshot();

        statisticsService.clear();

        assertEquals(0, statisticsService.getCurrentCount().size());
        assertEquals(0, statisticsService.getSnapshots().size());
    }
}
