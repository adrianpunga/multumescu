package dev.ipath.multumescu.listing.domain;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;

public record Listing(UUID id, UUID ownerId, String title, String description, String category,
                      ItemCondition condition, long priceCredits, String locality,
                      long version, Instant createdAt, Instant updatedAt) {
    public Listing {
        Objects.requireNonNull(id);
        Objects.requireNonNull(ownerId);
        title = text(title, 160);
        description = text(description, 5000);
        category = text(category, 80);
        locality = text(locality, 120);
        Objects.requireNonNull(condition);
        if (priceCredits < 0 || version < 0) {
            throw new IllegalArgumentException("Price and version must not be negative.");
        }
        createdAt = Objects.requireNonNull(createdAt).truncatedTo(ChronoUnit.MICROS);
        updatedAt = Objects.requireNonNull(updatedAt).truncatedTo(ChronoUnit.MICROS);
    }

    private static String text(String value, int max) {
        if (value == null || value.isBlank() || value.length() > max) {
            throw new IllegalArgumentException("Invalid listing text.");
        }
        return value.strip();
    }
}
