package dev.ipath.multumescu.reservation;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reservation_request", schema = "multumescu")
class ReservationRequestEntity {
    @Id UUID id;
    UUID listingId;
    UUID requesterId;
    @Enumerated(EnumType.STRING)
    ReservationRequests.Status status;
    Instant createdAt;
    Long purchasePrice;

    protected ReservationRequestEntity() {}
}
