package dev.ipath.multumescu.chat;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.sql.SQLException;
import java.util.UUID;
import javax.sql.DataSource;
import org.postgresql.PGConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
class ChatNotifications {
    private static final Logger log = LoggerFactory.getLogger(ChatNotifications.class);
    private final DataSource dataSource;
    private final ChatSocket socket;
    private Thread listener;

    ChatNotifications(DataSource dataSource, ChatSocket socket) {
        this.dataSource = dataSource;
        this.socket = socket;
    }

    @PostConstruct
    void start() {
        listener = Thread.ofVirtual().name("postgres-chat-notifications").start(this::listen);
    }

    @PreDestroy
    void stop() {
        listener.interrupt();
    }

    private void listen() {
        while (!Thread.currentThread().isInterrupted()) {
            try (var connection = dataSource.getConnection();
                    var statement = connection.createStatement()) {
                connection.setAutoCommit(true);
                statement.execute("LISTEN multumescu_chat");
                try {
                    var pg = connection.unwrap(PGConnection.class);
                    while (!Thread.currentThread().isInterrupted()) {
                        var notifications = pg.getNotifications(1000);
                        if (notifications == null) continue;
                        for (var event : notifications) {
                            if ("multumescu_chat".equals(event.getName())) {
                                dispatch(event.getParameter());
                            }
                        }
                    }
                } finally {
                    statement.execute("UNLISTEN multumescu_chat");
                }
            } catch (SQLException failure) {
                if (Thread.currentThread().isInterrupted()) return;
                log.warn("Chat notification connection failed; reconnecting", failure);
                socket.reconnectAll();
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException stopped) {
                    Thread.currentThread().interrupt();
                }
            }
        }
    }

    private void dispatch(String payload) {
        String[] parts = payload.split(":", -1);
        try {
            if (parts.length == 1) {
                socket.closeForReset(UUID.fromString(parts[0]));
            } else if (parts.length == 2) {
                socket.signal(UUID.fromString(parts[0]), UUID.fromString(parts[1]));
            }
        } catch (IllegalArgumentException malformed) {
            log.warn("Ignoring malformed chat notification");
        }
    }
}
