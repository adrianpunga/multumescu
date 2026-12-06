package dev.ipath.multumescu.listing.persistence;

import dev.ipath.multumescu.listing.domain.Listing;
import dev.ipath.multumescu.listing.domain.ItemCondition;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;

@Entity
@Getter
@Table(name = "listing", schema = "multumescu")
public class ListingEntity {
    @Id
    private UUID id;
    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;
    @Column(nullable = false, length = 160)
    private String title;
    @Column(nullable = false, length = 5000)
    private String description;
    @Column(nullable = false, length = 80)
    private String category;
    @Enumerated(EnumType.STRING)
    @Column(name = "item_condition", nullable = false, length = 20)
    private ItemCondition condition;
    @Column(name = "price_credits", nullable = false)
    private long priceCredits;
    @Column(nullable = false, length = 120)
    private String locality;
    @Version
    private Long version;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ListingEntity() { }

    static ListingEntity create(Listing listing) {
        var entity = new ListingEntity();
        entity.id = listing.id();
        entity.ownerId = listing.ownerId();
        entity.createdAt = listing.createdAt();
        entity.updateFrom(listing);
        return entity;
    }

    void updateFrom(Listing listing) {
        title = listing.title();
        description = listing.description();
        category = listing.category();
        condition = listing.condition();
        priceCredits = listing.priceCredits();
        locality = listing.locality();
        updatedAt = listing.updatedAt();
    }

    public Listing toDomain() {
        return new Listing(id, ownerId, title, description, category, condition, priceCredits,
                locality, version, createdAt, updatedAt);
    }
}
