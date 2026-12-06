package dev.ipath.multumescu.reservation.api;

import dev.ipath.multumescu.reservation.ReservationRequests;
import dev.ipath.multumescu.reservation.ReservationRequests.Request;
import dev.ipath.multumescu.reservation.ReservationRequests.Status;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/reservation-requests")
public class ReservationController {
    private final ReservationRequests requests;

    public ReservationController(ReservationRequests requests) {
        this.requests = requests;
    }

    public record Create(@NotNull UUID listingId) {}
    public record Change(@NotNull Status status) {}
    public record Checkout(@NotNull @Size(min = 1, max = 100)
                           Map<@NotNull UUID, @NotNull @Min(0) Long> items) {}
    public record RequestPage(List<Request> content, boolean last) {}

    @GetMapping("/availability")
    public ResponseEntity<List<ReservationRequests.Availability>> availability(
            @RequestParam @Size(min = 1, max = 100) List<UUID> listingIds, Principal principal) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(requests.availability(listingIds, principal == null ? null : actor(principal)));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void create(@Valid @RequestBody Create body, Principal principal) {
        requests.create(body.listingId(), actor(principal));
    }

    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void checkout(@Valid @RequestBody Checkout body, Principal principal) {
        requests.checkout(actor(principal), body.items());
    }

    @PatchMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void change(@PathVariable UUID id, @Valid @RequestBody Change body, Principal principal) {
        requests.change(id, actor(principal), body.status());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Request> detail(@PathVariable UUID id, Principal principal) {
        var result = requests.list(actor(principal), 0, id).stream().findFirst()
                .orElseThrow(() -> new dev.ipath.multumescu.reservation.ReservationRequestException(
                        dev.ipath.multumescu.reservation.ReservationRequestException.Reason.NOT_FOUND,
                        "Transaction not found."));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(result);
    }

    @GetMapping
    public RequestPage list(@RequestParam(defaultValue = "0") @Min(0) @Max(100000) int page,
                            @RequestParam(required = false) UUID requestId,
                            Principal principal) {
        var items = requests.list(actor(principal), page, requestId);
        return new RequestPage(items.stream().limit(20).toList(), items.size() <= 20);
    }

    private static UUID actor(Principal principal) {
        return UUID.fromString(principal.getName());
    }
}
