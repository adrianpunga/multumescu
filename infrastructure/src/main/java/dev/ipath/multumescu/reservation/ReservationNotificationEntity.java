package dev.ipath.multumescu.reservation;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reservation_notification", schema = "multumescu")
class ReservationNotificationEntity {
    @Id UUID id;
    UUID requestId;
    UUID recipientId;
    @Enumerated(EnumType.STRING)
    ReservationRequests.Status event;
    Instant createdAt;
    Instant readAt;
    Boolean automatic;

    protected ReservationNotificationEntity() {}
}
