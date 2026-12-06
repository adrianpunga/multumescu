package dev.ipath.multumescu.chat;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "chat_message", schema = "multumescu")
class ChatMessageEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    UUID conversationId;
    UUID senderId;
    String body;
    Instant createdAt;
    protected ChatMessageEntity() {}
}
