package dev.ipath.multumescu.listing.application;

import dev.ipath.multumescu.listing.domain.Listing;
import dev.ipath.multumescu.listing.domain.PageResult;
import java.util.UUID;

public interface ListingFavorites {
    PageResult<Listing> list(UUID accountId, int page, int size);
    boolean contains(UUID accountId, UUID listingId);
    boolean add(UUID accountId, UUID listingId);
    void remove(UUID accountId, UUID listingId);
}
