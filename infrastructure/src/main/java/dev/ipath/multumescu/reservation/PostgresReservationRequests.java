package dev.ipath.multumescu.reservation;

import static dev.ipath.multumescu.listing.persistence.ListingJpaRepository.SOLD_RESERVATION;

import static dev.ipath.multumescu.reservation.ReservationRequestException.Reason.*;

import dev.ipath.multumescu.listing.persistence.ListingEntity;
import dev.ipath.multumescu.listing.domain.Listing;
import dev.ipath.multumescu.wallet.WalletEntryEntity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(readOnly = true)
public class PostgresReservationRequests implements ReservationRequests {
    @PersistenceContext
    private EntityManager entities;

    private Listing lockListing(UUID id) {
        var entity = entities.find(ListingEntity.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (entity == null) throw new ReservationRequestException(NOT_FOUND, "Listing not found.");
        return entity.toDomain();
    }

    private boolean unavailable(UUID listingId) {
        return entities.createQuery("""
                SELECT count(r) FROM ReservationRequestEntity r
                WHERE r.listingId = :id AND r.status IN :statuses
                """, Long.class).setParameter("id", listingId)
                .setParameter("statuses", List.of(Status.ACCEPTED, Status.DELIVERED)).getSingleResult() > 0;
    }

    @Override
    @Transactional
    public void checkout(UUID requester, Map<UUID, Long> expectedPrices) {
        entities.createQuery("SELECT a FROM AccountProfileEntity a WHERE a.id = :account", Object.class)
                .setParameter("account", requester).setLockMode(LockModeType.PESSIMISTIC_WRITE).getSingleResult();
        var listingIds = expectedPrices.keySet().stream().sorted().toList();
        var listings = new java.util.LinkedHashMap<UUID, Listing>();
        BigDecimal total = BigDecimal.ZERO;
        for (UUID id : listingIds) {
            Listing listing;
            try {
                listing = lockListing(id);
            } catch (ReservationRequestException missing) {
                throw unavailable();
            }
            if (listing.ownerId().equals(requester)) {
                throw new ReservationRequestException(INVALID, "You cannot purchase your own listing.");
            }
            if (unavailable(id)) throw unavailable();
            if (listing.priceCredits() != expectedPrices.get(id)) {
                throw new ReservationRequestException(CONFLICT, "The listing price changed.");
            }
            total = total.add(BigDecimal.valueOf(listing.priceCredits()));
            listings.put(id, listing);
        }
        var balance = entities.createQuery("""
                SELECT coalesce(sum(cast(e.amount AS BigDecimal)), 0)
                FROM WalletEntryEntity e WHERE e.accountId = :account
                """, BigDecimal.class).setParameter("account", requester).getSingleResult();
        if (balance.compareTo(total) < 0) {
            throw new ReservationRequestException(CONFLICT, "Insufficient wallet balance.");
        }
        for (var listing : listings.values()) {
            var pending = entities.createQuery("""
                    SELECT r FROM ReservationRequestEntity r WHERE r.listingId = :listing
                    AND r.requesterId = :requester AND r.status = :pending
                    """, ReservationRequestEntity.class).setParameter("listing", listing.id())
                    .setParameter("requester", requester).setParameter("pending", Status.PENDING).getResultList();
            var request = pending.isEmpty() ? newRequest(listing.id(), requester) : pending.getFirst();
            request.status = Status.ACCEPTED;
            request.purchasePrice = expectedPrices.get(listing.id());
            entities.flush();
            postCredits(requester, -request.purchasePrice, dev.ipath.multumescu.wallet.WalletOperation.PURCHASE, request, listing);
            notifyRecipient(request.id, listing.ownerId(), Status.ACCEPTED, false);
            declineOtherRequests(request);
        }
    }

    private ReservationRequestEntity newRequest(UUID listingId, UUID requester) {
        var request = new ReservationRequestEntity();
        request.id = UUID.randomUUID();
        request.listingId = listingId;
        request.requesterId = requester;
        request.status = Status.PENDING;
        request.createdAt = Instant.now();
        entities.persist(request);
        return request;
    }

    private static ReservationRequestException unavailable() {
        return new ReservationRequestException(CONFLICT, "The listing is no longer available.");
    }

    @Override
    @Transactional
    public void create(UUID listingId, UUID requester) {
        var listing = lockListing(listingId);
        if (listing.ownerId().equals(requester)) {
            throw new ReservationRequestException(INVALID, "An owner cannot request their own listing.");
        }
        boolean pending = entities.createQuery("""
                SELECT count(r) FROM ReservationRequestEntity r WHERE r.listingId = :listing
                AND r.requesterId = :requester AND r.status = :pending
                """, Long.class).setParameter("listing", listingId).setParameter("requester", requester)
                .setParameter("pending", Status.PENDING).getSingleResult() > 0;
        requireChange(!pending && !unavailable(listingId));
        var request = newRequest(listingId, requester);
        notifyRecipient(request.id, listing.ownerId(), Status.PENDING, false);
    }

    @Override
    @Transactional
    public void change(UUID id, UUID actor, Status status) {
        if (status == Status.PENDING) {
            throw new ReservationRequestException(INVALID, "Pending is the initial status.");
        }
        // Read only the listing ID before its lock; load mutable request state after acquiring the lock.
        var ids = entities.createQuery("""
                SELECT r.listingId FROM ReservationRequestEntity r JOIN ListingEntity l ON l.id = r.listingId
                WHERE r.id = :id AND (l.ownerId = :actor OR r.requesterId = :actor)
                """, UUID.class).setParameter("id", id).setParameter("actor", actor).getResultList();
        if (ids.isEmpty()) throw new ReservationRequestException(NOT_FOUND, "Reservation request not found.");
        var listing = lockListing(ids.getFirst());
        var request = entities.find(ReservationRequestEntity.class, id);
        if (request == null) throw new ReservationRequestException(NOT_FOUND, "Reservation request not found.");
        UUID owner = listing.ownerId();
        if (status == Status.DELIVERED && owner.equals(actor)) {
            throw new ReservationRequestException(FORBIDDEN, "Only the requester can confirm receipt.");
        }
        if ((status == Status.ACCEPTED || status == Status.DECLINED) && !owner.equals(actor)) {
            throw new ReservationRequestException(FORBIDDEN, "Only the listing owner can decide on a request.");
        }
        boolean allowed = switch (status) {
            case ACCEPTED, DECLINED -> request.status == Status.PENDING && owner.equals(actor);
            case DELIVERED -> request.status == Status.ACCEPTED && request.requesterId.equals(actor);
            case CANCELLED -> (request.status == Status.PENDING || request.status == Status.ACCEPTED)
                    && (request.requesterId.equals(actor) || request.status == Status.ACCEPTED && owner.equals(actor));
            case PENDING -> false;
        };
        requireChange(allowed);
        if (status == Status.ACCEPTED) requireChange(!unavailable(request.listingId));
        request.status = status;
        entities.flush();
        notifyRecipient(id, owner.equals(actor) ? request.requesterId : owner, status, false);
        if (status == Status.ACCEPTED) declineOtherRequests(request);
        if ((status == Status.DELIVERED || status == Status.CANCELLED) && request.purchasePrice != null) {
            postCredits(status == Status.DELIVERED ? owner : request.requesterId, request.purchasePrice,
                    status == Status.DELIVERED ? dev.ipath.multumescu.wallet.WalletOperation.SALE : dev.ipath.multumescu.wallet.WalletOperation.REFUND, request, listing);
        }
    }

    private void postCredits(UUID account, long amount, dev.ipath.multumescu.wallet.WalletOperation operation, ReservationRequestEntity request, Listing listing) {
        if (amount != 0) entities.persist(new WalletEntryEntity(UUID.randomUUID(), account, amount, operation, request.id, listing.id(), listing.title()));
    }

    private void declineOtherRequests(ReservationRequestEntity accepted) {
        var others = entities.createQuery("""
                SELECT r FROM ReservationRequestEntity r WHERE r.listingId = :listing AND r.status = :pending
                """, ReservationRequestEntity.class).setParameter("listing", accepted.listingId)
                .setParameter("pending", Status.PENDING).getResultList();
        for (var request : others) {
            request.status = Status.DECLINED;
            notifyRecipient(request.id, request.requesterId, Status.DECLINED, true);
        }
    }

    private void notifyRecipient(UUID requestId, UUID recipient, Status event, boolean automatic) {
        var notification = new ReservationNotificationEntity();
        notification.id = UUID.randomUUID();
        notification.requestId = requestId;
        notification.recipientId = recipient;
        notification.event = event;
        notification.automatic = automatic;
        notification.createdAt = Instant.now();
        entities.persist(notification);
    }

    @Override
    public List<Request> list(UUID actor, int page, UUID requestId) {
        long offset = page * 20L;
        if (offset > Integer.MAX_VALUE) return List.of();
        String filter = requestId == null ? "" : " AND r.id = :requestId";
        var query = entities.createQuery("""
                SELECT r.id, r.listingId, l.title, r.status,
                    CASE WHEN l.ownerId = :actor THEN true ELSE false END,
                    r.purchasePrice, r.createdAt, u.id, u.displayName,
                    (SELECT c.id FROM ChatConversationEntity c
                     WHERE c.listingId = r.listingId AND c.interestedUserId = r.requesterId)
                FROM ReservationRequestEntity r JOIN ListingEntity l ON l.id = r.listingId
                JOIN AccountProfileEntity u ON u.id =
                    CASE WHEN l.ownerId = :actor THEN r.requesterId ELSE l.ownerId END
                WHERE (r.requesterId = :actor OR l.ownerId = :actor)
                """ + filter + " ORDER BY r.createdAt DESC, r.id", Object[].class).setParameter("actor", actor);
        if (requestId != null) query.setParameter("requestId", requestId);
        return query.setFirstResult((int) offset).setMaxResults(21).getResultList().stream()
                .map(row -> new Request((UUID) row[0], (UUID) row[1], (String) row[2],
                        (Status) row[3], (Boolean) row[4], (Long) row[5], (Instant) row[6], (UUID) row[7], (String) row[8], (UUID) row[9])).toList();
    }

    private static void requireChange(boolean allowed) {
        if (!allowed) throw new ReservationRequestException(CONFLICT, "The reservation request conflicts with its current state.");
    }

    @Override
    public List<Availability> availability(List<UUID> listingIds, UUID actor) {
        return entities.createQuery("""
                SELECT l.id,
                    CASE WHEN EXISTS (SELECT r.id FROM ReservationRequestEntity r
                        WHERE r.listingId = l.id AND r.status = :accepted) THEN true ELSE false END,
                    CASE WHEN l.ownerId = :actor THEN true ELSE false END,
                    CASE WHEN EXISTS (SELECT r.id FROM ReservationRequestEntity r
                        WHERE r.listingId = l.id AND r.requesterId = :actor AND r.status = :pending) THEN true ELSE false END,
                    CASE WHEN EXISTS (SELECT r.id FROM ReservationRequestEntity r
                        WHERE r.listingId = l.id AND r.status = :delivered) THEN true ELSE false END,
                    CASE WHEN EXISTS (SELECT r.id FROM ReservationRequestEntity r
                        WHERE r.listingId = l.id AND %s) THEN true ELSE false END
                FROM ListingEntity l WHERE l.id IN :ids
                """.formatted(SOLD_RESERVATION), Object[].class).setParameter("ids", listingIds).setParameter("actor", actor)
                .setParameter("accepted", Status.ACCEPTED).setParameter("pending", Status.PENDING)
                .setParameter("delivered", Status.DELIVERED).getResultList().stream()
                .map(row -> new Availability((UUID) row[0], (Boolean) row[1], (Boolean) row[2],
                        (Boolean) row[3], (Boolean) row[4], (Boolean) row[5])).toList();
    }
}
