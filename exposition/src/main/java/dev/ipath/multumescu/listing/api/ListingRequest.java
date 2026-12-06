package dev.ipath.multumescu.listing.api;

import dev.ipath.multumescu.listing.application.ListingData;
import dev.ipath.multumescu.listing.domain.ItemCondition;
import jakarta.validation.constraints.*;

public record ListingRequest(
        @NotBlank @Size(max = 160) String title,
        @NotBlank @Size(max = 5000) String description,
        @NotBlank @Size(max = 80) String category,
        @NotNull ItemCondition condition,
        @NotNull @PositiveOrZero Long priceCredits,
        @NotBlank @Size(max = 120) String locality) {

    public ListingData toData() {
        return new ListingData(title, description, category, condition, priceCredits, locality);
    }
}
