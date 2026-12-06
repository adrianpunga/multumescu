package dev.ipath.multumescu.listing.application;

import java.util.List;

public class InvalidListingPriceException extends IllegalArgumentException {
    private final List<Long> allowedValues;

    public InvalidListingPriceException(List<Long> allowedValues) {
        super("Choose one of the allowed listing prices.");
        this.allowedValues = List.copyOf(allowedValues);
    }

    public List<Long> allowedValues() { return allowedValues; }
}
