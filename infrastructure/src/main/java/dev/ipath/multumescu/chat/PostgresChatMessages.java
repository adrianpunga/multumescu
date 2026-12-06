package dev.ipath.multumescu.chat;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(readOnly = true)
public class PostgresChatMessages implements ChatMessages {
    @PersistenceContext
    private EntityManager entities;

    private static final String CONVERSATIONS = """
            SELECT c.id, c.listingId, coalesce(l.title, c.snapshotTitle),
                coalesce(u.displayName, concat(u.firstName, ' ', u.lastName)),
                CASE WHEN EXISTS (SELECT m.id FROM ChatMessageEntity m
                    WHERE m.conversationId = c.id AND m.senderId <> :account
                    AND m.id > coalesce(rs.lastReadMessageId, 0)) THEN true ELSE false END,
                coalesce(l.priceCredits, c.snapshotPrice),
                (SELECT m.body FROM ChatMessageEntity m WHERE m.conversationId = c.id
                    AND m.id = (SELECT max(recent.id) FROM ChatMessageEntity recent WHERE recent.conversationId = c.id)),
                (SELECT m.createdAt FROM ChatMessageEntity m WHERE m.conversationId = c.id
                    AND m.id = (SELECT max(recent.id) FROM ChatMessageEntity recent WHERE recent.conversationId = c.id)),
                CASE WHEN l.id IS NULL THEN 'UNAVAILABLE'
                    WHEN EXISTS (SELECT r.id FROM ReservationRequestEntity r
                    WHERE r.listingId = l.id AND r.status = :delivered) THEN 'DELIVERED'
                    WHEN EXISTS (SELECT r.id FROM ReservationRequestEntity r
                    WHERE r.listingId = l.id AND r.status = :accepted) THEN 'RESERVED'
                    ELSE 'AVAILABLE' END
            FROM ChatConversationEntity c
            LEFT JOIN ListingEntity l ON l.id = c.listingId
            JOIN AccountProfileEntity u ON u.id =
                CASE WHEN c.ownerId = :account THEN c.interestedUserId ELSE c.ownerId END
            LEFT JOIN ChatReadStateEntity rs ON rs.conversationId = c.id AND rs.accountId = :account
            WHERE (c.ownerId = :account OR c.interestedUserId = :account)
            """;

    @Override
    @Transactional
    public Optional<SentMessage> sendQuestion(UUID listingId, UUID senderId, String body) {
        // Coordinate first messages with listing edits/deletion before retaining their context.
        if (entities.find(dev.ipath.multumescu.listing.persistence.ListingEntity.class,
                listingId, LockModeType.PESSIMISTIC_READ) == null) return Optional.empty();
        // Retain atomic creation when two first messages target the same absent conversation.
        var ids = entities.createNativeQuery("""
                INSERT INTO multumescu.chat_conversation (id, listing_id, owner_id, interested_user_id, snapshot_title, snapshot_price)
                SELECT :id, id, owner_id, :sender, title, price_credits FROM multumescu.listing
                WHERE id = :listing AND owner_id <> :sender
                ON CONFLICT (listing_id, interested_user_id)
                DO UPDATE SET interested_user_id = EXCLUDED.interested_user_id
                RETURNING id
                """, UUID.class).setParameter("id", UUID.randomUUID()).setParameter("sender", senderId)
                .setParameter("listing", listingId).getResultList();
        if (ids.isEmpty()) return Optional.empty();
        return reply((UUID) ids.getFirst(), senderId, body);
    }

    @Override
    @Transactional
    public Optional<SentMessage> reply(UUID id, UUID sender, String body) {
        var conversation = participant(id, sender, true);
        if (conversation.isEmpty()) return Optional.empty();
        var message = new ChatMessageEntity();
        message.conversationId = id;
        message.senderId = sender;
        message.body = body;
        message.createdAt = Instant.now();
        entities.persist(message);
        var c = conversation.get();
        return Optional.of(new SentMessage(id, message.id,
                c.ownerId.equals(sender) ? c.interestedUserId : c.ownerId));
    }

    private Optional<ChatConversationEntity> participant(UUID id, UUID account, boolean lock) {
        var query = entities.createQuery("""
                SELECT c FROM ChatConversationEntity c
                WHERE c.id = :id AND (c.ownerId = :account OR c.interestedUserId = :account)
                """, ChatConversationEntity.class).setParameter("id", id).setParameter("account", account);
        if (lock) query.setLockMode(LockModeType.PESSIMISTIC_WRITE);
        return query.getResultList().stream().findFirst();
    }

    private List<Conversation> conversations(String suffix, UUID account, UUID id, int offset, int limit) {
        var query = entities.createQuery(CONVERSATIONS + suffix, Object[].class).setParameter("account", account)
                .setParameter("delivered", dev.ipath.multumescu.reservation.ReservationRequests.Status.DELIVERED)
                .setParameter("accepted", dev.ipath.multumescu.reservation.ReservationRequests.Status.ACCEPTED);
        if (id != null) query.setParameter("id", id);
        return query.setFirstResult(offset).setMaxResults(limit).getResultList().stream()
                .map(row -> new Conversation((UUID) row[0], (UUID) row[1], (String) row[2],
                        (String) row[3], (Boolean) row[4], (Long) row[5], (String) row[6], (Instant) row[7], ListingStatus.valueOf((String) row[8]))).toList();
    }

    @Override
    public long unreadCount(UUID account) {
        return entities.createQuery("""
                SELECT count(c) FROM ChatConversationEntity c
                LEFT JOIN ChatReadStateEntity rs ON rs.conversationId = c.id AND rs.accountId = :account
                WHERE (c.ownerId = :account OR c.interestedUserId = :account)
                AND EXISTS (SELECT m.id FROM ChatMessageEntity m
                    WHERE m.conversationId = c.id AND m.senderId <> :account
                    AND m.id > coalesce(rs.lastReadMessageId, 0))
                """, Long.class).setParameter("account", account).getSingleResult();
    }

    @Override
    public List<Conversation> inbox(UUID account, int page) {
        long offset = page * 20L;
        if (offset > Integer.MAX_VALUE) return List.of();
        return conversations("""
                ORDER BY (SELECT max(m.id) FROM ChatMessageEntity m WHERE m.conversationId = c.id) DESC, c.id
                """, account, null, (int) offset, 21);
    }

    @Override
    public Optional<Conversation> find(UUID id, UUID account) {
        return conversations(" AND c.id = :id", account, id, 0, 1).stream().findFirst();
    }

    @Override
    public Optional<Conversation> findForListing(UUID listingId, UUID account) {
        return conversations(" AND c.listingId = :id AND c.interestedUserId = :account",
                account, listingId, 0, 1).stream().findFirst();
    }

    @Override
    public List<Message> history(UUID id, UUID account, long before) {
        return entities.createQuery("""
                SELECT m FROM ChatMessageEntity m JOIN ChatConversationEntity c ON c.id = m.conversationId
                WHERE c.id = :id AND (c.ownerId = :account OR c.interestedUserId = :account) AND m.id < :before
                ORDER BY m.id DESC
                """, ChatMessageEntity.class).setParameter("id", id).setParameter("account", account)
                .setParameter("before", before).setMaxResults(31).getResultList().stream()
                .map(m -> new Message(m.id, m.senderId.equals(account), m.body, m.createdAt)).toList();
    }

    @Override
    @Transactional
    public void markRead(UUID id, UUID account, long messageId) {
        // Lock the conversation to serialize absent read-state creation and preserve monotonic progress.
        if (participant(id, account, true).isEmpty()) return;
        var message = entities.find(ChatMessageEntity.class, messageId);
        if (message == null || !message.conversationId.equals(id)) return;
        var state = entities.find(ChatReadStateEntity.class, new ChatReadStateEntity.Key(id, account));
        if (state == null) {
            state = new ChatReadStateEntity();
            state.conversationId = id;
            state.accountId = account;
            state.lastReadMessageId = messageId;
            entities.persist(state);
        } else {
            state.lastReadMessageId = Math.max(state.lastReadMessageId, messageId);
        }
    }
}
