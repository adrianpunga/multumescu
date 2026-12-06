package dev.ipath.multumescu.listing.application;

import dev.ipath.multumescu.listing.domain.*;
import java.time.Clock;
import java.util.UUID;

public class ListingService {
    private final ListingRepository repository;
    private final Clock clock;
    private final ListingPricePolicy prices;

    public ListingService(ListingRepository repository, Clock clock, ListingPricePolicy prices) {
        this.repository = repository;
        this.clock = clock;
        this.prices = prices;
    }

    public PageResult<ListingView> listOwned(UUID ownerId, ListingQuery query) {
        return repository.findOwned(ownerId, query).map(ListingMapper::toView);
    }

    public PageResult<ListingView> list(ListingQuery query) {
        return repository.findAll(query).map(ListingMapper::toView);
    }

    public ListingView get(UUID id) { return ListingMapper.toView(find(id)); }

    public ListingView create(UUID actorId, ListingData data) {
        prices.requireAllowed(data.priceCredits());
        return ListingMapper.toView(repository.create(ListingMapper.create(actorId, data, clock.instant())));
    }

    public ListingView update(UUID id, UUID actorId, long expectedVersion, ListingData data) {
        Listing listing = findOwned(id, actorId);
        checkVersion(listing, expectedVersion);
        prices.requireAllowed(data.priceCredits());
        return ListingMapper.toView(repository.update(ListingMapper.update(listing, data, clock.instant())));
    }

    public void delete(UUID id, UUID actorId, long expectedVersion) {
        checkVersion(findOwned(id, actorId), expectedVersion);
        repository.delete(id, expectedVersion);
    }

    private Listing findOwned(UUID id, UUID actorId) {
        Listing listing = find(id);
        if (!listing.ownerId().equals(actorId)) {
            throw new ListingOwnershipException();
        }
        return listing;
    }

    private Listing find(UUID id) {
        return repository.findById(id).orElseThrow(() -> new ListingNotFoundException(id));
    }

    private void checkVersion(Listing listing, long expectedVersion) {
        if (listing.version() != expectedVersion) throw new ListingVersionException();
    }
}
