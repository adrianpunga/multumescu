package dev.ipath.multumescu.listing.domain;

import java.util.Locale;

public final class ListingCategory {
    private ListingCategory() {}

    public static String canonicalName(String value) {
        if (value == null) return null;
        return switch (value.strip().toLowerCase(Locale.ROOT)) {
            case "mobilier", "furniture" -> "Furniture";
            case "toy", "toys & games" -> "Toys & Games";
            default -> value;
        };
    }
}
