package dev.ipath.multumescu.listing;

import dev.ipath.multumescu.listing.application.*;
import dev.ipath.multumescu.listing.domain.*;
import dev.ipath.multumescu.listing.persistence.TransactionalListingPhotos;
import java.util.UUID;
import dev.ipath.multumescu.wallet.WalletEntryEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.function.Supplier;
import dev.ipath.multumescu.wallet.CreditRules;
import dev.ipath.multumescu.account.AccountProfiles;
import dev.ipath.multumescu.account.IncompletePublishingProfileException;
import dev.ipath.multumescu.listing.persistence.ListingEntity;
import jakarta.persistence.LockModeType;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class TransactionalListingService implements ListingUseCases {
    private final ListingService delegate;
    private final TransactionalListingPhotos photos;
    @PersistenceContext
    private EntityManager entities;

    private final CreditRules creditRules;
    private final AccountProfiles profiles;

    public TransactionalListingService(ListingService delegate, TransactionalListingPhotos photos,
            CreditRules creditRules, AccountProfiles profiles) {
        this.delegate = delegate;
        this.photos = photos;

        this.creditRules = creditRules;
        this.profiles = profiles;
    }

    public PageResult<ListingView> listOwned(UUID ownerId, ListingQuery query) {
        return delegate.listOwned(ownerId, query);
    }

    public PageResult<ListingView> list(ListingQuery query) { return delegate.list(query); }
    public ListingView get(UUID id) { return delegate.get(id); }
    @Transactional
    public ListingView create(UUID actorId, ListingData data) {
        return write(() -> {
            if (!profiles.get(actorId).canPublish()) throw new IncompletePublishingProfileException();
            var listing = delegate.create(actorId, data);
            var rules = creditRules.current();
            if (rules.publicationEnabled() && rules.publicationAmount() > 0) {
                entities.persist(new WalletEntryEntity(listing.id(), actorId, rules.publicationAmount(), dev.ipath.multumescu.wallet.WalletOperation.PUBLICATION_REWARD, listing.id(), listing.id(), listing.title()));
            }
            return listing;
        });
    }
    @Transactional
    public ListingView update(UUID id, UUID actorId, long version, ListingData data) {
        return write(() -> {
            var listing = delegate.update(id, actorId, version, data);
            entities.createQuery("""
                    UPDATE ChatConversationEntity SET snapshotTitle = :title, snapshotPrice = :price
                    WHERE listingId = :id
                    """).setParameter("title", listing.title()).setParameter("price", listing.priceCredits())
                    .setParameter("id", id).executeUpdate();
            return listing;
        });
    }
    @Transactional
    public void delete(UUID id, UUID actorId, long version) {
        write(() -> {
            var listing = entities.find(ListingEntity.class, id, LockModeType.PESSIMISTIC_WRITE);
            if (listing != null && listing.toDomain().ownerId().equals(actorId)) {
                boolean paid = entities.createQuery("""
                        SELECT count(r) FROM ReservationRequestEntity r
                        WHERE r.listingId = :id AND r.status = :accepted AND r.purchasePrice IS NOT NULL
                        """, Long.class).setParameter("id", id)
                        .setParameter("accepted", dev.ipath.multumescu.reservation.ReservationRequests.Status.ACCEPTED)
                        .getSingleResult() > 0;
                if (paid) throw new ListingConflictException(null);
            }
            photos.removeFilesAfterListingDeletion(id);
            delegate.delete(id, actorId, version);
            return null;
        });
    }

    private <T> T write(Supplier<T> operation) {
        try {
            return operation.get();
        } catch (OptimisticLockingFailureException exception) {
            throw new ListingVersionException();
        } catch (DataIntegrityViolationException exception) {
            throw new ListingConflictException(exception);
        }
    }
}
