package dev.ipath.multumescu.listing.application;

import dev.ipath.multumescu.listing.domain.ItemCondition;
import java.time.Instant;
import java.util.UUID;

public record ListingView(UUID id, String title, String description, String category,
                          ItemCondition condition, long priceCredits, String locality,
                          long version, Instant createdAt, Instant updatedAt) {
}
