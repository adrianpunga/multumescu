package dev.ipath.multumescu.listing.application;

import dev.ipath.multumescu.listing.domain.Listing;
import dev.ipath.multumescu.listing.domain.ListingCategory;
import java.time.Instant;
import java.util.UUID;

public final class ListingMapper {
    private ListingMapper() { }

    static Listing create(UUID ownerId, ListingData data, Instant now) {
        return new Listing(UUID.randomUUID(), ownerId, data.title(), data.description(), ListingCategory.canonicalName(data.category()),
                data.condition(), data.priceCredits(), data.locality(), 0, now, now);
    }

    static Listing update(Listing listing, ListingData data, Instant now) {
        return new Listing(listing.id(), listing.ownerId(), data.title(), data.description(), ListingCategory.canonicalName(data.category()),
                data.condition(), data.priceCredits(), data.locality(), listing.version(), listing.createdAt(), now);
    }

    public static ListingView toView(Listing listing) {
        return new ListingView(listing.id(), listing.title(), listing.description(), listing.category(),
                listing.condition(), listing.priceCredits(), listing.locality(), listing.version(),
                listing.createdAt(), listing.updatedAt());
    }
}
