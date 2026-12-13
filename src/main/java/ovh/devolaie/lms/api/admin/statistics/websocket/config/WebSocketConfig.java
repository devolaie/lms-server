package ovh.devolaie.lms.api.admin.statistics.websocket.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import ovh.devolaie.lms.api.admin.statistics.websocket.WebSocketStatisticsEndpoint;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {
    private final WebSocketStatisticsEndpoint webSocketStatisticsEndpoint;

    public WebSocketConfig(WebSocketStatisticsEndpoint webSocketStatisticsEndpoint) {
        this.webSocketStatisticsEndpoint = webSocketStatisticsEndpoint;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(
                        webSocketStatisticsEndpoint,
                        "/api/v1/admin/statistics")
                .setAllowedOrigins("*");
    }
}
