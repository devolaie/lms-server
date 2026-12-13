package ovh.devolaie.lms.api.admin.statistics.websocket;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.AbstractWebSocketHandler;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

@Component
public class WebSocketStatisticsEndpoint
        extends AbstractWebSocketHandler {

    private final Set<WebSocketSession> sessions =
            new CopyOnWriteArraySet<>();

    @Override
    public void afterConnectionEstablished(
            WebSocketSession session
    ) throws Exception {
        System.err.println("Connected: " + session.getId());
        sessions.add(session);
    }

    @Override
    public void afterConnectionClosed(
            WebSocketSession session,
            CloseStatus status) throws Exception {
        sessions.remove(session);
    }

    public void broadcastPush(String message) {
        TextMessage textMessage = new TextMessage(message);
        sessions.removeIf(session -> {
            if (!session.isOpen()) {
                return true;
            }

            try {
                session.sendMessage(textMessage);
                return false;
            } catch (IOException e) {
                return true;
            }
        });
    }
}
