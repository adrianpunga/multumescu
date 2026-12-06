package dev.ipath.multumescu.listing.persistence;

import dev.ipath.multumescu.listing.application.ListingFavorites;
import dev.ipath.multumescu.listing.domain.Listing;
import dev.ipath.multumescu.listing.domain.PageResult;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(readOnly = true)
class PostgresListingFavorites implements ListingFavorites {
    @PersistenceContext
    private EntityManager entities;

    @Override
    public PageResult<Listing> list(UUID accountId, int page, int size) {
        var listings = entities.createQuery("""
                SELECT listing FROM ListingFavoriteEntity favorite
                JOIN ListingEntity listing ON listing.id = favorite.listingId
                WHERE favorite.accountId = :accountId
                ORDER BY favorite.savedAt DESC, favorite.listingId
                """, ListingEntity.class).setParameter("accountId", accountId)
                .setFirstResult(Math.multiplyExact(page, size)).setMaxResults(size)
                .getResultList().stream().map(ListingEntity::toDomain).toList();
        long total = entities.createQuery("""
                SELECT count(f) FROM ListingFavoriteEntity f WHERE f.accountId = :accountId
                """, Long.class).setParameter("accountId", accountId).getSingleResult();
        return new PageResult<>(listings, page, size, total);
    }

    @Override
    public boolean contains(UUID accountId, UUID listingId) {
        return entities.find(ListingFavoriteEntity.class, new ListingFavoriteEntity.Key(accountId, listingId)) != null;
    }

    @Override
    @Transactional
    public boolean add(UUID accountId, UUID listingId) {
        // Serialize saves for the listing, including simultaneous duplicate requests and deletion.
        if (entities.find(ListingEntity.class, listingId, LockModeType.PESSIMISTIC_WRITE) == null) return false;
        if (!contains(accountId, listingId)) entities.persist(new ListingFavoriteEntity(accountId, listingId));
        return true;
    }

    @Override
    @Transactional
    public void remove(UUID accountId, UUID listingId) {
        if (entities.find(ListingEntity.class, listingId, LockModeType.PESSIMISTIC_WRITE) == null) return;
        entities.createQuery("""
                DELETE FROM ListingFavoriteEntity WHERE accountId = :accountId AND listingId = :listingId
                """).setParameter("accountId", accountId).setParameter("listingId", listingId).executeUpdate();
    }
}
