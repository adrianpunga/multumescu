package dev.ipath.multumescu.listing.persistence;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface ListingJpaRepository extends JpaRepository<ListingEntity, UUID>,
        JpaSpecificationExecutor<ListingEntity> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select listing from ListingEntity listing where listing.id = :id")
    Optional<ListingEntity> findLockedById(UUID id);
}
