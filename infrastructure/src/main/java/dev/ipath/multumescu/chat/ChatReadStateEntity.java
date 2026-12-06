package dev.ipath.multumescu.chat;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "chat_read_state", schema = "multumescu")
@IdClass(ChatReadStateEntity.Key.class)
class ChatReadStateEntity {
    @Id UUID conversationId;
    @Id UUID accountId;
    long lastReadMessageId;
    protected ChatReadStateEntity() {}

    public static class Key implements Serializable {
        public UUID conversationId;
        public UUID accountId;
        public Key() {}
        public Key(UUID conversationId, UUID accountId) {
            this.conversationId = conversationId;
            this.accountId = accountId;
        }
        @Override public boolean equals(Object other) {
            return other instanceof Key key && Objects.equals(conversationId, key.conversationId)
                    && Objects.equals(accountId, key.accountId);
        }
        @Override public int hashCode() { return Objects.hash(conversationId, accountId); }
    }
}
