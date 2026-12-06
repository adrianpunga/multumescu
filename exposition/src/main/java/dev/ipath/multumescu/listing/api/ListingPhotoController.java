package dev.ipath.multumescu.listing.api;

import dev.ipath.multumescu.listing.application.ListingPhotos;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Path;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/listings/{listingId}/photos")
class ListingPhotoController {
    private final ListingPhotos photos;

    ListingPhotoController(ListingPhotos photos) {
        this.photos = photos;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<PhotoResponse> upload(@PathVariable UUID listingId, @RequestPart("file") MultipartFile file,
            Principal principal) throws IOException {
        try (var input = file.getInputStream()) {
            var photo = photos.upload(listingId, UUID.fromString(principal.getName()), input);
            var body = PhotoResponse.from(listingId, photo);
            return ResponseEntity.created(URI.create(body.imageUrl())).body(body);
        }
    }

    @GetMapping
    List<PhotoResponse> gallery(@PathVariable UUID listingId) {
        return photos.gallery(listingId).stream().map(photo -> PhotoResponse.from(listingId, photo)).toList();
    }

    @PutMapping("/{photoId}/cover")
    ResponseEntity<Void> setCover(@PathVariable UUID listingId, @PathVariable UUID photoId, Principal principal) {
        photos.setCover(listingId, photoId, UUID.fromString(principal.getName()));
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{photoId}")
    ResponseEntity<Void> delete(@PathVariable UUID listingId, @PathVariable UUID photoId, Principal principal) {
        photos.delete(listingId, photoId, UUID.fromString(principal.getName()));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/cover")
    ResponseEntity<FileSystemResource> cover(@PathVariable UUID listingId) {
        return jpeg(photos.image(listingId, null, true));
    }

    @GetMapping("/{photoId}")
    ResponseEntity<FileSystemResource> image(@PathVariable UUID listingId, @PathVariable UUID photoId) {
        return jpeg(photos.image(listingId, photoId, false));
    }

    @GetMapping("/{photoId}/thumbnail")
    ResponseEntity<FileSystemResource> thumbnail(@PathVariable UUID listingId, @PathVariable UUID photoId) {
        return jpeg(photos.image(listingId, photoId, true));
    }

    private static ResponseEntity<FileSystemResource> jpeg(Path path) {
        return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.noCache()).body(new FileSystemResource(path));
    }

    record PhotoResponse(UUID id, int position, String imageUrl, String thumbnailUrl) {
        static PhotoResponse from(UUID listingId, ListingPhotos.Photo photo) {
            String imageUrl = "/api/v1/listings/" + listingId + "/photos/" + photo.id();
            return new PhotoResponse(photo.id(), photo.position(), imageUrl, imageUrl + "/thumbnail");
        }
    }
}
