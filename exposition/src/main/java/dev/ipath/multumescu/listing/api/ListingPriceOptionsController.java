package dev.ipath.multumescu.listing.api;

import dev.ipath.multumescu.listing.application.ListingPricePolicy;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ListingPriceOptionsController {
    private final ListingPricePolicy policy;

    ListingPriceOptionsController(ListingPricePolicy policy) { this.policy = policy; }

    @GetMapping("/api/v1/listing-price-options")
    ResponseEntity<List<Long>> options() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(policy.values());
    }
}
