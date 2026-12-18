package dev.ipath.multumescu.listing.persistence;

import dev.ipath.multumescu.listing.application.ListingConflictException;
import dev.ipath.multumescu.listing.application.ListingNotFoundException;
import dev.ipath.multumescu.listing.application.ListingOwnershipException;
import dev.ipath.multumescu.reservation.ReservationRequests.Status;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface ListingJpaRepository extends JpaRepository<ListingEntity, UUID>,
        JpaSpecificationExecutor<ListingEntity> {
    String SOLD_RESERVATION = """
            (r.status = :delivered OR (r.status = :accepted AND r.purchasePrice IS NOT NULL))
            """;

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select listing from ListingEntity listing where listing.id = :id")
    Optional<ListingEntity> findLockedById(UUID id);

    @Query("select count(r) from ReservationRequestEntity r where r.listingId = :id and " + SOLD_RESERVATION)
    long countSales(UUID id, Status delivered, Status accepted);

    default void lockEditableOwnedListing(UUID id, UUID actorId) {
        var listing = findLockedById(id).orElseThrow(() -> new ListingNotFoundException(id));
        if (!listing.getOwnerId().equals(actorId)) {
            throw new ListingOwnershipException();
        }
        if (countSales(id, Status.DELIVERED, Status.ACCEPTED) > 0) {
            throw new ListingConflictException("A sold listing cannot be modified.", null);
        }
    }
}
