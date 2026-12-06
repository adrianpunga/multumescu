package dev.ipath.multumescu.listing.application;

import java.io.InputStream;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

public interface ListingPhotos {
    record Photo(UUID id, int position) {}

    Photo upload(UUID listingId, UUID actorId, InputStream image);
    void setCover(UUID listingId, UUID photoId, UUID actorId);
    void delete(UUID listingId, UUID photoId, UUID actorId);
    List<Photo> gallery(UUID listingId);
    Path image(UUID listingId, UUID photoId, boolean thumbnail);
}
