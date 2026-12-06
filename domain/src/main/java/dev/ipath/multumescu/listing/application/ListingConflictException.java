package dev.ipath.multumescu.listing.application;

public class ListingConflictException extends RuntimeException {
    public ListingConflictException(Throwable cause) {
        super("The operation conflicts with stored data.", cause);
    }
}
