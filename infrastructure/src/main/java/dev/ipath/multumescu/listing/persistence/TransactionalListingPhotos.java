package dev.ipath.multumescu.listing.persistence;

import dev.ipath.multumescu.listing.application.InvalidListingPhotoException;
import dev.ipath.multumescu.listing.application.ListingNotFoundException;
import dev.ipath.multumescu.listing.application.ListingOwnershipException;
import dev.ipath.multumescu.listing.application.ListingPhotos;
import dev.ipath.multumescu.listing.application.ListingPhotoNotFoundException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
@Transactional(readOnly = true)
public class TransactionalListingPhotos implements ListingPhotos {
    private static final int MAX_PHOTOS = 8;
    private final ListingJpaRepository listings;
    private final ListingPhotoRepository photos;
    private final LocalPhotoStorage storage;

    TransactionalListingPhotos(ListingJpaRepository listings, ListingPhotoRepository photos,
            LocalPhotoStorage storage) {
        this.listings = listings;
        this.photos = photos;
        this.storage = storage;
    }

    @Override
    @Transactional
    public Photo upload(UUID listingId, UUID actorId, InputStream image) {
        requireOwner(listingId, actorId);

        var gallery = photos.findByListingIdOrderByPosition(listingId);
        if (gallery.size() >= MAX_PHOTOS) {
            throw new InvalidListingPhotoException("A listing can have at most eight photos.");
        }

        var decoded = storage.decode(image);
        UUID id = UUID.randomUUID();
        int position = gallery.isEmpty() ? 0 : gallery.getLast().position() + 1;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) storage.delete(id);
            }
        });
        storage.save(id, decoded);
        photos.saveAndFlush(new ListingPhotoEntity(id, listingId, position));
        return new Photo(id, position);
    }

    @Override
    @Transactional
    public void setCover(UUID listingId, UUID photoId, UUID actorId) {
        requireOwner(listingId, actorId);
        var photo = findPhoto(listingId, photoId);
        if (photo.position() > 0) {
            photos.moveToFront(listingId, photoId, photo.position());
        }
    }

    @Override
    @Transactional
    public void delete(UUID listingId, UUID photoId, UUID actorId) {
        requireOwner(listingId, actorId);
        photos.delete(findPhoto(listingId, photoId));
        removeFilesAfterCommit(List.of(photoId));
    }

    @Override
    public List<Photo> gallery(UUID listingId) {
        if (!listings.existsById(listingId)) throw new ListingNotFoundException(listingId);
        return photos.findByListingIdOrderByPosition(listingId).stream()
                .map(photo -> new Photo(photo.id(), photo.position())).toList();
    }

    @Override
    public Path image(UUID listingId, UUID photoId, boolean thumbnail) {
        var photo = (photoId == null ? photos.findFirstByListingIdOrderByPosition(listingId)
                : photos.findByListingIdAndId(listingId, photoId))
                .orElseThrow(ListingPhotoNotFoundException::new);
        Path path = storage.path(photo.id(), thumbnail);
        if (!Files.isRegularFile(path)) throw new ListingPhotoNotFoundException();
        return path;
    }

    @Transactional
    public void removeFilesAfterListingDeletion(UUID listingId) {
        lockListing(listingId);
        removeFilesAfterCommit(photos.findByListingIdOrderByPosition(listingId).stream()
                .map(ListingPhotoEntity::id).toList());
    }

    private void removeFilesAfterCommit(List<UUID> photoIds) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                photoIds.forEach(storage::delete);
            }
        });
    }

    private ListingPhotoEntity findPhoto(UUID listingId, UUID photoId) {
        return photos.findByListingIdAndId(listingId, photoId).orElseThrow(ListingPhotoNotFoundException::new);
    }

    private void requireOwner(UUID listingId, UUID actorId) {
        if (!lockListing(listingId).getOwnerId().equals(actorId)) {
            throw new ListingOwnershipException();
        }
    }

    private ListingEntity lockListing(UUID id) {
        return listings.findLockedById(id).orElseThrow(() -> new ListingNotFoundException(id));
    }
}
