package dev.ipath.multumescu.listing.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "listing_photo", schema = "multumescu")
class ListingPhotoEntity {
    @Id
    private UUID id;
    @Column(name = "listing_id", nullable = false)
    private UUID listingId;
    @Column(nullable = false)
    private int position;

    protected ListingPhotoEntity() {}

    ListingPhotoEntity(UUID id, UUID listingId, int position) {
        this.id = id;
        this.listingId = listingId;
        this.position = position;
    }

    UUID id() { return id; }
    int position() { return position; }
}
