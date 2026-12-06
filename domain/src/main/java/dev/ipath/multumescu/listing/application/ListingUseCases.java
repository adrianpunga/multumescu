package dev.ipath.multumescu.listing.application;

import dev.ipath.multumescu.listing.domain.ListingQuery;
import dev.ipath.multumescu.listing.domain.PageResult;
import java.util.UUID;

public interface ListingUseCases {
    PageResult<ListingView> list(ListingQuery query);
    PageResult<ListingView> listOwned(UUID ownerId, ListingQuery query);
    ListingView get(UUID id);
    ListingView create(UUID actorId, ListingData data);
    ListingView update(UUID id, UUID actorId, long expectedVersion, ListingData data);
    void delete(UUID id, UUID actorId, long expectedVersion);
}
