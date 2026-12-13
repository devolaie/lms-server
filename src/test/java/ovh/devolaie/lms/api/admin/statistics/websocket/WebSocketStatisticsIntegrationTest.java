package ovh.devolaie.lms.api.admin.statistics.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.firebase.auth.FirebaseAuth;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(
        locations = "classpath:application-test.properties"
)
@ActiveProfiles("test")
public class WebSocketStatisticsIntegrationTest {
    @LocalServerPort
    private int port;

    @MockitoBean
    private FirebaseAuth firebaseAuth;

    @Autowired
    private WebSocketStatisticsEndpoint webSocketEndpoint;

    @Autowired
    private ObjectMapper objectMapper;

    private StandardWebSocketClient webSocketClient;
    private WebSocketSession clientSession;
    private BlockingQueue<String> receivedMessages;

    @BeforeEach
    void setup() throws Exception {
        webSocketClient = new StandardWebSocketClient();
        receivedMessages = new LinkedBlockingQueue<>();
    }

    @AfterEach
    void teardown() throws Exception {
        if (clientSession != null && clientSession.isOpen()) {
            clientSession.close();
        }
    }

    @Test
    void testWebSocketConnection() throws Exception {
        String wsUrl = "ws://localhost:" + port + "/api/v1/admin/statistics";

        clientSession = webSocketClient.execute(
                new TextWebSocketHandler() {
                    @Override
                    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
                        receivedMessages.add(message.getPayload());
                    }
                },
                wsUrl
        ).get(5, TimeUnit.SECONDS);

        assertTrue(clientSession.isOpen());
    }

    @Test
    void testBroadcastMessage() throws Exception {
        String wsUrl = "ws://localhost:" + port + "/api/v1/admin/statistics";

        clientSession = webSocketClient.execute(
                new TextWebSocketHandler() {
                    @Override
                    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
                        receivedMessages.add(message.getPayload());
                    }
                },
                wsUrl
        ).get(5, TimeUnit.SECONDS);

        String testMessage = "Test broadcast message";
        webSocketEndpoint.broadcastPush(testMessage);

        String received = receivedMessages.poll(5, TimeUnit.SECONDS);

        assertNotNull(received);
        assertEquals(testMessage, received);
    }

    @Test
    void testBroadcastToMultipleClients() throws Exception {
        String wsUrl = "ws://localhost:" + port + "/api/v1/admin/statistics";

        BlockingQueue<String> receivedMessages1 = new LinkedBlockingQueue<>();
        BlockingQueue<String> receivedMessages2 = new LinkedBlockingQueue<>();

        WebSocketSession session1 = webSocketClient.execute(
                new TextWebSocketHandler() {
                    @Override
                    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
                        receivedMessages1.add(message.getPayload());
                    }
                },
                wsUrl
        ).get(5, TimeUnit.SECONDS);

        WebSocketSession session2 = webSocketClient.execute(
                new TextWebSocketHandler() {
                    @Override
                    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
                        receivedMessages2.add(message.getPayload());
                    }
                },
                wsUrl
        ).get(5, TimeUnit.SECONDS);

        String testMessage = "Broadcast to all";
        webSocketEndpoint.broadcastPush(testMessage);

        String received1 = receivedMessages1.poll(5, TimeUnit.SECONDS);
        String received2 = receivedMessages2.poll(5, TimeUnit.SECONDS);

        assertNotNull(received1);
        assertNotNull(received2);
        assertEquals(testMessage, received1);
        assertEquals(testMessage, received2);

        session1.close();
        session2.close();
    }

    @Test
    void testBroadcastJsonStatistics() throws Exception {
        String wsUrl = "ws://localhost:" + port + "/api/v1/admin/statistics";

        clientSession = webSocketClient.execute(
                new TextWebSocketHandler() {
                    @Override
                    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
                        receivedMessages.add(message.getPayload());
                    }
                },
                wsUrl
        ).get(5, TimeUnit.SECONDS);

        Map<String, Object> statsData = Map.of(
                "timestamp", System.currentTimeMillis(),
                "current", Map.of("GET /api/v1/test", 5L),
                "aggregated", Map.of("GET /api/v1/test", 10L)
        );

        String json = objectMapper.writeValueAsString(statsData);
        webSocketEndpoint.broadcastPush(json);

        String received = receivedMessages.poll(5, TimeUnit.SECONDS);
        assertNotNull(received);

        @SuppressWarnings("unchecked")
        Map<String, Object> parsedData = objectMapper.readValue(received, Map.class);

        assertTrue(parsedData.containsKey("timestamp"));
        assertTrue(parsedData.containsKey("current"));
        assertTrue(parsedData.containsKey("aggregated"));
    }

    @Test
    void testClosedSessionsAreRemoved() throws Exception {
        String wsUrl = "ws://localhost:" + port + "/api/v1/admin/statistics";

        WebSocketSession tempSession = webSocketClient.execute(
                new TextWebSocketHandler(),
                wsUrl
        ).get(5, TimeUnit.SECONDS);

        assertTrue(tempSession.isOpen());
        tempSession.close();

        Thread.sleep(100);
        assertDoesNotThrow(() -> webSocketEndpoint.broadcastPush("test"));
    }
}
