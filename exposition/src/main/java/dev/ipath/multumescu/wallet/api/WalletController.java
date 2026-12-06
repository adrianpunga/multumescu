package dev.ipath.multumescu.wallet.api;

import dev.ipath.multumescu.wallet.WalletReader;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.security.Principal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/wallet")
class WalletController {
    private final WalletReader wallet;

    WalletController(WalletReader wallet) {
        this.wallet = wallet;
    }

    record EntryResponse(UUID id, String amount, Instant createdAt, dev.ipath.multumescu.wallet.WalletOperation operation, UUID referenceId, UUID listingId, String referenceTitle) {}
    record WalletResponse(String balance, String pendingIncoming, List<EntryResponse> entries, boolean last) {}

    @GetMapping
    ResponseEntity<WalletResponse> read(Principal principal,
            @RequestParam(defaultValue = "0") @Min(0) @Max(100000) int page) {
        var result = wallet.read(UUID.fromString(principal.getName()), page);
        var entries = result.entries().stream()
                .map(entry -> new EntryResponse(entry.id(), Long.toString(entry.amount()), entry.createdAt(), entry.operation(), entry.referenceId(), entry.listingId(), entry.referenceTitle()))
                .toList();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new WalletResponse(result.balance().toString(), result.pendingIncoming().toString(), entries, result.last()));
    }
}
