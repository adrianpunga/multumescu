package dev.ipath.multumescu.chat;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "chat_conversation", schema = "multumescu")
class ChatConversationEntity {
    @Id UUID id;
    UUID listingId;
    UUID ownerId;
    UUID interestedUserId;
    Instant createdAt;
    String snapshotTitle;
    long snapshotPrice;
    protected ChatConversationEntity() {}
}
