package dev.ipath.multumescu.listing.application;

import java.util.UUID;

public class ListingNotFoundException extends RuntimeException {
    public ListingNotFoundException(UUID id) {
        super("Listing " + id + " was not found.");
    }
}
