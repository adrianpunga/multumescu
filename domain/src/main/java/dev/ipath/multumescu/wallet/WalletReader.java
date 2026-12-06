package dev.ipath.multumescu.wallet;

import java.math.BigInteger;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface WalletReader {
    record Entry(UUID id, long amount, Instant createdAt, WalletOperation operation, UUID referenceId, UUID listingId, String referenceTitle) {}
    record Page(BigInteger balance, BigInteger pendingIncoming, List<Entry> entries, boolean last) {}

    Page read(UUID accountId, int page);
}
