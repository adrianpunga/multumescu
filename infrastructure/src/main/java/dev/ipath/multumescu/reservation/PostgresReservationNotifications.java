package dev.ipath.multumescu.reservation;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(readOnly = true)
public class PostgresReservationNotifications implements ReservationNotifications {
    @PersistenceContext
    private EntityManager entities;

    @Override
    public List<Notification> list(UUID recipient, int page) {
        long offset = page * 20L;
        if (offset > Integer.MAX_VALUE) return List.of();
        return entities.createQuery("""
                SELECT n.id, n.requestId, l.title, n.event, n.createdAt,
                    CASE WHEN n.readAt IS NOT NULL THEN true ELSE false END,
                    CASE WHEN n.event <> :declined
                         OR n.automatic = false THEN actor.displayName ELSE null END,
                    CASE WHEN l.ownerId <> n.recipientId THEN true ELSE false END, n.automatic, r.purchasePrice
                FROM ReservationNotificationEntity n
                JOIN ReservationRequestEntity r ON r.id = n.requestId
                JOIN ListingEntity l ON l.id = r.listingId
                JOIN AccountProfileEntity actor ON actor.id =
                    CASE WHEN l.ownerId = n.recipientId THEN r.requesterId ELSE l.ownerId END
                WHERE n.recipientId = :recipient
                ORDER BY n.createdAt DESC, n.id DESC
                """, Object[].class).setParameter("declined", ReservationRequests.Status.DECLINED).setParameter("recipient", recipient)
                .setFirstResult((int) offset).setMaxResults(21).getResultList().stream()
                .map(row -> new Notification((UUID) row[0], (UUID) row[1], (String) row[2],
                        (ReservationRequests.Status) row[3], (Instant) row[4], (Boolean) row[5],
                        (String) row[6], (Boolean) row[7], (Boolean) row[8], (Long) row[9])).toList();
    }

    @Override
    public long unreadCount(UUID recipient) {
        return entities.createQuery("""
                SELECT count(n) FROM ReservationNotificationEntity n
                WHERE n.recipientId = :recipient AND n.readAt IS NULL
                """, Long.class).setParameter("recipient", recipient).getSingleResult();
    }

    @Override
    @Transactional
    public boolean markRead(UUID recipient, UUID id) {
        return entities.createQuery("""
                UPDATE ReservationNotificationEntity SET readAt = coalesce(readAt, :now)
                WHERE recipientId = :recipient AND id = :id
                """).setParameter("now", Instant.now()).setParameter("recipient", recipient)
                .setParameter("id", id).executeUpdate() == 1;
    }
}
