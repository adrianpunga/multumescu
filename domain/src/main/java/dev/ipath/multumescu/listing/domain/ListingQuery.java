package dev.ipath.multumescu.listing.domain;

import java.util.Objects;

public record ListingQuery(int page, int size, SortField sort, boolean ascending,
                           String text, String category, ItemCondition condition, String locality,
                           Long minPriceCredits, Long maxPriceCredits) {
    public enum SortField { CREATED_AT, UPDATED_AT, PRICE, TITLE }

    public ListingQuery(int page, int size, SortField sort, boolean ascending) {
        this(page, size, sort, ascending, null, null, null, null, null, null);
    }

    public ListingQuery {
        if (page < 0 || page > 100000 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Invalid pagination limits.");
        }
        Objects.requireNonNull(sort);
        if ((minPriceCredits != null && minPriceCredits < 0)
                || (maxPriceCredits != null && maxPriceCredits < 0)
                || (minPriceCredits != null && maxPriceCredits != null && minPriceCredits > maxPriceCredits)) {
            throw new IllegalArgumentException("Invalid price range.");
        }
        text = normalize(text);
        category = ListingCategory.canonicalName(normalize(category));
        locality = normalize(locality);
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
