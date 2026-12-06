package dev.ipath.multumescu.listing.persistence;

import dev.ipath.multumescu.listing.application.InvalidListingPhotoException;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
class LocalPhotoStorage {
    private static final Logger LOG = LoggerFactory.getLogger(LocalPhotoStorage.class);
    private static final int MAX_PIXELS = 24_000_000;
    private final Path directory;

    LocalPhotoStorage(@Value("${multumescu.photos.directory:./listing-photos}") Path directory) {
        this.directory = directory.toAbsolutePath().normalize();
    }

    BufferedImage decode(InputStream image) {
        try (var stream = new MemoryCacheImageInputStream(image)) {
            var readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw invalidImage();
            var reader = readers.next();
            try {
                String format = reader.getFormatName();
                if (!format.equalsIgnoreCase("JPEG") && !format.equalsIgnoreCase("PNG")) throw invalidImage();
                reader.setInput(stream, true, true);
                if ((long) reader.getWidth(0) * reader.getHeight(0) > MAX_PIXELS) {
                    throw new InvalidListingPhotoException("Photo exceeds 24 megapixels.");
                }
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        } catch (IOException exception) {
            throw invalidImage();
        }
    }

    void save(UUID id, BufferedImage image) {
        try {
            Files.createDirectories(directory);
            write(id, image, 2000, false);
            write(id, image, 480, true);
        } catch (IOException | RuntimeException exception) {
            delete(id);
            if (exception instanceof IOException failure) throw new UncheckedIOException(failure);
            throw (RuntimeException) exception;
        }
    }

    Path path(UUID id, boolean thumbnail) {
        return directory.resolve(id + (thumbnail ? "-thumb.jpg" : ".jpg"));
    }

    void delete(UUID id) {
        for (boolean thumbnail : new boolean[]{false, true}) {
            try {
                Files.deleteIfExists(path(id, thumbnail));
            } catch (IOException exception) {
                LOG.warn("Could not remove listing photo {}", id, exception);
            }
        }
    }

    private void write(UUID id, BufferedImage image, int maxEdge, boolean thumbnail) throws IOException {
        double scale = Math.min(1.0, (double) maxEdge / Math.max(image.getWidth(), image.getHeight()));
        int width = Math.max(1, (int) Math.round(image.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(image.getHeight() * scale));
        var rendition = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        var graphics = rendition.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.setBackground(java.awt.Color.WHITE);
            graphics.clearRect(0, 0, width, height);
            graphics.drawImage(image, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }
        try (var output = Files.newOutputStream(path(id, thumbnail), java.nio.file.StandardOpenOption.CREATE_NEW)) {
            if (!ImageIO.write(rendition, "JPEG", output)) {
                throw new IOException("JPEG encoder is unavailable.");
            }
        }
    }

    private static InvalidListingPhotoException invalidImage() {
        return new InvalidListingPhotoException("Upload a valid JPEG or PNG image.");
    }
}
