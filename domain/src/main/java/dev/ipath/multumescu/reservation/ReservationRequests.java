package dev.ipath.multumescu.reservation;

import java.util.List;
import java.util.UUID;

public interface ReservationRequests {
    enum Status { PENDING, ACCEPTED, DECLINED, CANCELLED, DELIVERED }
    record Request(UUID id, UUID listingId, String title, Status status, boolean received, Long purchasePrice, java.time.Instant createdAt, UUID participantId, String participantName, UUID conversationId) {}
    record Availability(UUID listingId, boolean reserved, boolean owned, boolean pending, boolean delivered, boolean sold) {}

    void create(UUID listingId, UUID requester);
    void checkout(UUID requester, java.util.Map<UUID, Long> expectedPrices);
    void change(UUID id, UUID actor, Status status);
    List<Request> list(UUID actor, int page, UUID requestId);
    List<Availability> availability(List<UUID> listingIds, UUID actor);
}
