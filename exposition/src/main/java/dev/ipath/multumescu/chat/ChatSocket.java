package dev.ipath.multumescu.chat;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Configuration
@EnableWebSocket
public class ChatSocket extends TextWebSocketHandler implements WebSocketConfigurer {
    private final dev.ipath.multumescu.account.EmailCredentials credentials;

    public ChatSocket(dev.ipath.multumescu.account.EmailCredentials credentials) {
        this.credentials = credentials;
    }

    private boolean valid(WebSocketSession session) {
        Object version = session.getAttributes().get(
                dev.ipath.multumescu.account.api.EmailSessionVersionFilter.VERSION_ATTRIBUTE);
        return !(version instanceof Long value)
                || credentials.sessionIsCurrent(UUID.fromString(session.getPrincipal().getName()), value);
    }

    void closeForReset(UUID accountId) {
        sessions.values().forEach(session -> {
            if (accountId.toString().equals(session.getPrincipal().getName())) {
                sessions.remove(session.getId());
                try {
                    session.close(CloseStatus.POLICY_VIOLATION);
                } catch (IOException ignored) {
                    // The connection may already be closed.
                }
            }
        });
    }

    private final ConcurrentHashMap<String, WebSocketSession> sessions = new ConcurrentHashMap<>();

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(this, "/api/v1/chat/live/events").addInterceptors(
                new org.springframework.web.socket.server.support.HttpSessionHandshakeInterceptor());
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws IOException {
        if (session.getPrincipal() == null) {
            session.close(CloseStatus.POLICY_VIOLATION);
            return;
        }
        sessions.put(session.getId(), new ConcurrentWebSocketSessionDecorator(session, 3000, 8192));
        if (!valid(session)) {
            sessions.remove(session.getId());
            session.close(CloseStatus.POLICY_VIOLATION);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.remove(session.getId());
    }

    void reconnectAll() {
        sessions.values().forEach(session -> {
            sessions.remove(session.getId());
            try {
                session.close(CloseStatus.SERVICE_RESTARTED);
            } catch (IOException ignored) {
                // The connection may already be closed.
            }
        });
    }

    void signal(UUID recipient, UUID conversation) {
        sessions.values().forEach(session -> {
            if (!recipient.toString().equals(session.getPrincipal().getName())) return;
            try {
                if (!valid(session)) {
                    sessions.remove(session.getId());
                    session.close(CloseStatus.POLICY_VIOLATION);
                    return;
                }
                session.sendMessage(new TextMessage(conversation.toString()));
            } catch (IOException | RuntimeException failure) {
                sessions.remove(session.getId());
                try {
                    session.close(CloseStatus.SERVER_ERROR);
                } catch (IOException ignored) {
                    // The transport has already failed.
                }
            }
        });
    }
}
