package dev.ipath.multumescu.listing.application;

import dev.ipath.multumescu.listing.domain.ItemCondition;
import dev.ipath.multumescu.listing.domain.Listing;
import dev.ipath.multumescu.listing.domain.ListingRepository;
import java.time.*;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ListingServiceTest {
    private final UUID ownerId = UUID.randomUUID();
    private final ListingRepository repository = mock(ListingRepository.class);
    private final Instant now = Instant.parse("2026-11-10T10:00:00Z");
    private ListingService service;
    private final ListingData data = new ListingData(" Chair ", "A useful chair", "Furniture",
            ItemCondition.GOOD, 10, "Bucharest");

    @BeforeEach
    void setUp() {
        service = new ListingService(repository, Clock.fixed(now, ZoneOffset.UTC),
                new ListingPricePolicy(java.util.List.of(0L, 10L, 50L, 100L, 500L)));
    }

    @Test
    void updatePreservesIdentityAndCreationTime() {
        Listing listing = ListingMapper.create(ownerId, data, now.minusSeconds(60));
        var replacement = new ListingData("Desk", "A desk", "Furniture", ItemCondition.FAIR, 10, "Cluj");
        when(repository.findById(listing.id())).thenReturn(Optional.of(listing));
        when(repository.update(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var result = service.update(listing.id(), ownerId, 0, replacement);
        assertEquals(listing.id(), result.id());
        assertEquals(listing.createdAt(), result.createdAt());
        assertEquals(now, result.updatedAt());
        assertEquals("Desk", result.title());
        assertEquals("Chair", listing.title());
    }

    @Test
    void matchingDeletePassesVersionToPersistencePort() {
        Listing listing = ListingMapper.create(ownerId, data, now);
        when(repository.findById(listing.id())).thenReturn(Optional.of(listing));
        service.delete(listing.id(), ownerId, 0);
        verify(repository).delete(listing.id(), 0);
    }

    @Test
    void createsWithServerIdentityAndClock() {
        when(repository.create(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var result = service.create(ownerId, data);
        assertNotNull(result.id());
        assertEquals("Chair", result.title());
        assertEquals(now, result.createdAt());
        assertEquals(now, result.updatedAt());
        assertEquals(0, result.version());
    }

    @Test
    void missingListingRaisesNotFound() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());
        assertThrows(ListingNotFoundException.class, () -> service.get(id));
    }

    @Test
    void staleUpdateDoesNotMutateOrFlush() {
        Listing listing = ListingMapper.create(ownerId, data, now);
        when(repository.findById(listing.id())).thenReturn(Optional.of(listing));
        assertThrows(ListingVersionException.class, () -> service.update(listing.id(), ownerId, 1, data));
        verify(repository, never()).update(any());
        assertEquals("Chair", listing.title());
    }

    @Test
    void staleDeleteDoesNotDelete() {
        Listing listing = ListingMapper.create(ownerId, data, now);
        when(repository.findById(listing.id())).thenReturn(Optional.of(listing));
        assertThrows(ListingVersionException.class, () -> service.delete(listing.id(), ownerId, 1));
        verify(repository, never()).delete(any(), anyLong());
    }

    @Test
    void negativePriceCannotEnterPersistenceModel() {
        var invalid = new ListingData("Chair", "Description", "Furniture", ItemCondition.GOOD, -1, "Bucharest");
        assertThrows(IllegalArgumentException.class, () -> service.create(ownerId, invalid));
        verifyNoInteractions(repository);
    }

    @Test
    void onlyConfiguredValuesCanBeCreated() {
        when(repository.create(any())).thenAnswer(invocation -> invocation.getArgument(0));
        for (long price : java.util.List.of(0L, 10L, 50L, 100L, 500L)) {
            var input = new ListingData("Chair", "Description", "Furniture", ItemCondition.GOOD, price, "Bucharest");
            assertEquals(price, service.create(ownerId, input).priceCredits());
        }
        for (long price : java.util.List.of(1L, 20L, 25L, 501L, Long.MAX_VALUE)) {
            var input = new ListingData("Chair", "Description", "Furniture", ItemCondition.GOOD, price, "Bucharest");
            assertThrows(InvalidListingPriceException.class, () -> service.create(ownerId, input));
        }
        verify(repository, times(5)).create(any());
    }

    @Test
    void legacyPriceCanBeReadButNeedsAnAllowedReplacementOnUpdate() {
        var legacyData = new ListingData("Chair", "Description", "Furniture", ItemCondition.GOOD, 20, "Bucharest");
        var listing = ListingMapper.create(ownerId, legacyData, now);
        when(repository.findById(listing.id())).thenReturn(Optional.of(listing));
        assertEquals(20, service.get(listing.id()).priceCredits());
        assertThrows(InvalidListingPriceException.class, () -> service.update(listing.id(), ownerId, 0, legacyData));
        verify(repository, never()).update(any());
        when(repository.update(any())).thenAnswer(invocation -> invocation.getArgument(0));
        assertEquals(10, service.update(listing.id(), ownerId, 0, data).priceCredits());
    }
}
