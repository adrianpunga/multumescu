package dev.ipath.multumescu.listing.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface ListingPhotoRepository extends JpaRepository<ListingPhotoEntity, UUID> {
    List<ListingPhotoEntity> findByListingIdOrderByPosition(UUID listingId);
    Optional<ListingPhotoEntity> findByListingIdAndId(UUID listingId, UUID photoId);
    Optional<ListingPhotoEntity> findFirstByListingIdOrderByPosition(UUID listingId);

    @Modifying
    @Query("""
            update ListingPhotoEntity photo
            set photo.position = case when photo.id = :photoId then 0 else photo.position + 1 end
            where photo.listingId = :listingId and photo.position <= :position
            """)
    void moveToFront(UUID listingId, UUID photoId, int position);
}
