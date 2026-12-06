package dev.ipath.multumescu.listing.domain;

import java.util.Optional;
import java.util.UUID;

public interface ListingRepository {
    Optional<Listing> findById(UUID id);
    PageResult<Listing> findAll(ListingQuery query);
    PageResult<Listing> findOwned(UUID ownerId, ListingQuery query);
    Listing create(Listing listing);
    Listing update(Listing listing);
    void delete(UUID id, long expectedVersion);
}
