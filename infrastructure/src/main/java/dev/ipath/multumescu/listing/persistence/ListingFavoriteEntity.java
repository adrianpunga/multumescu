package dev.ipath.multumescu.listing.persistence;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "listing_favorite", schema = "multumescu")
@IdClass(ListingFavoriteEntity.Key.class)
class ListingFavoriteEntity {
    @Id UUID accountId;
    @Id UUID listingId;
    Instant savedAt;

    protected ListingFavoriteEntity() {}

    ListingFavoriteEntity(UUID accountId, UUID listingId) {
        this.accountId = accountId;
        this.listingId = listingId;
        this.savedAt = Instant.now();
    }

    public static class Key implements Serializable {
        public UUID accountId;
        public UUID listingId;
        public Key() {}
        public Key(UUID accountId, UUID listingId) {
            this.accountId = accountId;
            this.listingId = listingId;
        }
        @Override public boolean equals(Object other) {
            return other instanceof Key key && Objects.equals(accountId, key.accountId)
                    && Objects.equals(listingId, key.listingId);
        }
        @Override public int hashCode() {
            return Objects.hash(accountId, listingId);
        }
    }
}
