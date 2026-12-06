package dev.ipath.multumescu.listing.api;

import dev.ipath.multumescu.listing.application.ListingUseCases;
import dev.ipath.multumescu.listing.domain.ListingQuery;
import dev.ipath.multumescu.listing.domain.ItemCondition;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.net.URI;
import java.security.Principal;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/listings")
public class ListingController {
    private static final Map<String, ListingQuery.SortField> SORT_FIELDS = Map.of(
            "createdAt", ListingQuery.SortField.CREATED_AT, "updatedAt", ListingQuery.SortField.UPDATED_AT,
            "priceCredits", ListingQuery.SortField.PRICE, "title", ListingQuery.SortField.TITLE);
    private final ListingUseCases service;

    public ListingController(ListingUseCases service) { this.service = service; }

    @GetMapping
    public PageResponse<ListingResponse> list(
            @RequestParam(defaultValue = "0") @Min(0) @Max(100000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "createdAt") String sort,
            @RequestParam(defaultValue = "DESC") @Pattern(regexp = "ASC|DESC") String direction,
            @RequestParam(required = false) @Size(max = 160) String q,
            @RequestParam(required = false) @Size(max = 80) String category,
            @RequestParam(required = false) ItemCondition condition,
            @RequestParam(required = false) @Size(max = 120) String locality,
            @RequestParam(required = false) @PositiveOrZero Long minPriceCredits,
            @RequestParam(required = false) @PositiveOrZero Long maxPriceCredits) {
        if (!SORT_FIELDS.containsKey(sort)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported sort field.");
        }
        if (minPriceCredits != null && maxPriceCredits != null && minPriceCredits > maxPriceCredits) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Minimum price cannot exceed maximum price.");
        }
        var query = new ListingQuery(page, size, SORT_FIELDS.get(sort), direction.equals("ASC"),
                q, category, condition, locality, minPriceCredits, maxPriceCredits);
        return PageResponse.from(service.list(query).map(ListingResponse::from));
    }

    @GetMapping("/mine")
    public PageResponse<ListingResponse> mine(Principal principal,
            @RequestParam(defaultValue = "0") @Min(0) @Max(100000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        var query = new ListingQuery(page, size, ListingQuery.SortField.CREATED_AT, false);
        return PageResponse.from(service.listOwned(actorId(principal), query).map(ListingResponse::from));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ListingResponse> get(@PathVariable UUID id) {
        var listing = ListingResponse.from(service.get(id));
        return ResponseEntity.ok().eTag(tag(listing.version())).body(listing);
    }

    @PostMapping
    public ResponseEntity<ListingResponse> create(Principal principal, @Valid @RequestBody ListingRequest request) {
        var listing = ListingResponse.from(service.create(actorId(principal), request.toData()));
        return ResponseEntity.created(URI.create("/api/v1/listings/" + listing.id()))
                .eTag(tag(listing.version())).body(listing);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ListingResponse> update(@PathVariable UUID id, Principal principal,
            @RequestHeader(value = HttpHeaders.IF_MATCH, required = false) String ifMatch,
            @Valid @RequestBody ListingRequest request) {
        var listing = ListingResponse.from(service.update(id, actorId(principal), version(ifMatch), request.toData()));
        return ResponseEntity.ok().eTag(tag(listing.version())).body(listing);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id, Principal principal,
            @RequestHeader(value = HttpHeaders.IF_MATCH, required = false) String ifMatch) {
        service.delete(id, actorId(principal), version(ifMatch));
        return ResponseEntity.noContent().build();
    }

    private static UUID actorId(Principal principal) {
        return UUID.fromString(principal.getName());
    }

    private static String tag(long version) { return "\"" + version + "\""; }

    private static long version(String value) {
        if (value == null) {
            throw new ResponseStatusException(HttpStatus.PRECONDITION_REQUIRED, "If-Match is required.");
        }
        if (!value.matches("\"[0-9]+\"")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "If-Match must contain one quoted numeric ETag.");
        }
        try {
            return Long.parseLong(value.substring(1, value.length() - 1));
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid ETag version.");
        }
    }
}
