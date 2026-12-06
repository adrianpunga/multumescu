package dev.ipath.multumescu.chat;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ChatMessages {
    record SentMessage(UUID conversationId, long messageId, UUID recipient) {}
    enum ListingStatus { AVAILABLE, RESERVED, DELIVERED, UNAVAILABLE }
    record Conversation(UUID id, UUID listingId, String title, String participant, boolean unread,
                        long priceCredits, String lastMessage, Instant lastMessageAt, ListingStatus listingStatus) {}
    record Message(long id, boolean mine, String body, Instant createdAt) {}

    Optional<SentMessage> sendQuestion(UUID listingId, UUID senderId, String body);
    Optional<SentMessage> reply(UUID conversationId, UUID senderId, String body);
    long unreadCount(UUID account);
    List<Conversation> inbox(UUID account, int page);
    Optional<Conversation> find(UUID conversationId, UUID account);
    Optional<Conversation> findForListing(UUID listingId, UUID account);
    List<Message> history(UUID conversationId, UUID account, long before);
    void markRead(UUID conversationId, UUID account, long messageId);
}
