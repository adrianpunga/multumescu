package dev.ipath.multumescu.listing.application;

public class ListingVersionException extends RuntimeException {
    public ListingVersionException() {
        super("The listing has changed. Retrieve it again before retrying.");
    }
}
