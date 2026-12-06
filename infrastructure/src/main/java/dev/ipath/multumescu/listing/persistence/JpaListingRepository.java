package dev.ipath.multumescu.listing.persistence;

import dev.ipath.multumescu.listing.domain.*;
import dev.ipath.multumescu.listing.application.ListingNotFoundException;
import dev.ipath.multumescu.listing.application.ListingVersionException;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
public class JpaListingRepository implements ListingRepository {
    private final ListingJpaRepository jpa;

    public JpaListingRepository(ListingJpaRepository jpa) { this.jpa = jpa; }

    @Override
    public Optional<Listing> findById(UUID id) { return jpa.findById(id).map(ListingEntity::toDomain); }

    @Override
    public PageResult<Listing> findAll(ListingQuery query) {
        return findPage(query, ListingFilters.matching(query).and(ListingFilters.notDelivered()));
    }

    @Override
    public PageResult<Listing> findOwned(UUID ownerId, ListingQuery query) {
        return findPage(query, ListingFilters.matching(query).and((root, criteria, builder) ->
                builder.equal(root.get("ownerId"), java.util.Objects.requireNonNull(ownerId))));
    }

    private PageResult<Listing> findPage(ListingQuery query,
            org.springframework.data.jpa.domain.Specification<ListingEntity> specification) {
        String property = switch (query.sort()) {
            case CREATED_AT -> "createdAt";
            case UPDATED_AT -> "updatedAt";
            case PRICE -> "priceCredits";
            case TITLE -> "title";
        };
        var direction = query.ascending() ? Sort.Direction.ASC : Sort.Direction.DESC;
        var page = jpa.findAll(specification, PageRequest.of(query.page(), query.size(),
                Sort.by(direction, property).and(Sort.by("id"))));
        return new PageResult<>(page.getContent().stream().map(ListingEntity::toDomain).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements());
    }

    @Override
    public Listing create(Listing listing) {
        return jpa.saveAndFlush(ListingEntity.create(listing)).toDomain();
    }

    @Override
    public Listing update(Listing listing) {
        var entity = find(listing.id());
        checkVersion(entity, listing.version());
        entity.updateFrom(listing);
        jpa.flush();
        return entity.toDomain();
    }

    @Override
    public void delete(UUID id, long expectedVersion) {
        var entity = find(id);
        checkVersion(entity, expectedVersion);
        jpa.delete(entity);
        jpa.flush();
    }

    private ListingEntity find(UUID id) {
        return jpa.findById(id).orElseThrow(() -> new ListingNotFoundException(id));
    }

    private void checkVersion(ListingEntity entity, long version) {
        if (entity.getVersion() != version) throw new ListingVersionException();
    }
}
