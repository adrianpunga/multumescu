package dev.ipath.multumescu.listing.api;

import dev.ipath.multumescu.listing.application.ListingFavorites;
import dev.ipath.multumescu.listing.application.ListingMapper;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.security.Principal;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/favorites")
class ListingFavoriteController {
    private final ListingFavorites favorites;

    ListingFavoriteController(ListingFavorites favorites) {
        this.favorites = favorites;
    }

    @GetMapping
    PageResponse<ListingResponse> list(Principal principal,
            @RequestParam(defaultValue = "0") @Min(0) @Max(100000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return PageResponse.from(favorites.list(accountId(principal), page, size).map(ListingMapper::toView).map(ListingResponse::from));
    }

    @GetMapping("/{listingId}")
    Map<String, Boolean> status(Principal principal, @PathVariable UUID listingId) {
        return Map.of("saved", favorites.contains(accountId(principal), listingId));
    }

    @PutMapping("/{listingId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void add(Principal principal, @PathVariable UUID listingId) {
        if (!favorites.add(accountId(principal), listingId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found.");
        }
    }

    @DeleteMapping("/{listingId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(Principal principal, @PathVariable UUID listingId) {
        favorites.remove(accountId(principal), listingId);
    }

    private static UUID accountId(Principal principal) {
        return UUID.fromString(principal.getName());
    }
}
