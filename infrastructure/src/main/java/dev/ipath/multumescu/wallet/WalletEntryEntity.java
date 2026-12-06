package dev.ipath.multumescu.wallet;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "wallet_entry", schema = "multumescu")
public class WalletEntryEntity {
    @Id
    UUID id;

    @Column(name = "account_id")
    UUID accountId;

    long amount;

    @Column(name = "created_at")
    Instant createdAt;

    @jakarta.persistence.Enumerated(jakarta.persistence.EnumType.STRING)
    WalletOperation operation;
    UUID referenceId;
    UUID listingId;
    String referenceTitle;

    protected WalletEntryEntity() {}

    public WalletEntryEntity(UUID id, UUID accountId, long amount, WalletOperation operation, UUID referenceId, UUID listingId, String referenceTitle) {
        this.id = id;
        this.accountId = accountId;
        this.amount = amount;
        this.createdAt = Instant.now();
        this.operation = operation;
        this.referenceId = referenceId;
        this.listingId = listingId;
        this.referenceTitle = referenceTitle;
    }
}
