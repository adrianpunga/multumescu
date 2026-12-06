package dev.ipath.multumescu.listing.application;

import dev.ipath.multumescu.listing.domain.ItemCondition;

public record ListingData(String title, String description, String category,
                          ItemCondition condition, long priceCredits, String locality) {
}
