package dev.ipath.multumescu.listing.application;

import java.util.List;
import java.util.HashSet;

public record ListingPricePolicy(List<Long> values) {
    public ListingPricePolicy {
        if (values == null || values.isEmpty() || values.stream().anyMatch(value ->
                value == null || value < 0 || value > 9_007_199_254_740_991L)
                || new HashSet<>(values).size() != values.size() || !values.contains(0L)) {
            throw new IllegalArgumentException("Allowed listing prices must be unique nonnegative safe integers and include zero.");
        }
        values = values.stream().sorted().toList();
    }

    public void requireAllowed(long price) {
        if (!values.contains(price)) throw new InvalidListingPriceException(values);
    }
}
