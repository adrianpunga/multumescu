package dev.ipath.multumescu.listing.application;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ListingPricePolicyTest {
    @Test
    void configurationIsDefensivelyCopiedSortedAndUsedForValidation() {
        var input = new ArrayList<>(List.of(25L, 0L, 10L));
        var policy = new ListingPricePolicy(input);
        input.clear();
        assertEquals(List.of(0L, 10L, 25L), policy.values());
        assertDoesNotThrow(() -> policy.requireAllowed(25));
        assertThrows(InvalidListingPriceException.class, () -> policy.requireAllowed(50));
        assertThrows(UnsupportedOperationException.class, () -> policy.values().add(500L));
    }

    @Test
    void invalidConfigurationFailsImmediately() {
        assertThrows(IllegalArgumentException.class, () -> new ListingPricePolicy(null));
        for (var invalid : List.of(List.<Long>of(), List.of(10L), List.of(0L, -1L),
                List.of(0L, 10L, 10L), List.of(0L, Long.MAX_VALUE), Arrays.asList(0L, null))) {
            assertThrows(IllegalArgumentException.class, () -> new ListingPricePolicy(invalid));
        }
    }
}
