package dev.ipath.multumescu.reservation;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ReservationNotifications {
    record Notification(UUID id, UUID requestId, String title, ReservationRequests.Status event,
                        Instant createdAt, boolean read, String actorName, boolean actorIsOwner, Boolean automatic, Long purchasePrice) {}

    List<Notification> list(UUID recipient, int page);
    long unreadCount(UUID recipient);
    boolean markRead(UUID recipient, UUID id);
}
