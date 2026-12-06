package dev.ipath.multumescu.listing.api;

import dev.ipath.multumescu.listing.application.ListingView;
import dev.ipath.multumescu.listing.domain.ItemCondition;
import java.time.Instant;
import java.util.UUID;

public record ListingResponse(UUID id, String title, String description, String category,
                              ItemCondition condition, long priceCredits, String locality,
                              long version, Instant createdAt, Instant updatedAt, String coverPhotoUrl) {
    public static ListingResponse from(ListingView view) {
        return new ListingResponse(view.id(), view.title(), view.description(), view.category(),
                view.condition(), view.priceCredits(), view.locality(), view.version(),
                view.createdAt(), view.updatedAt(),
                "/api/v1/listings/" + view.id() + "/photos/cover");
    }
}
