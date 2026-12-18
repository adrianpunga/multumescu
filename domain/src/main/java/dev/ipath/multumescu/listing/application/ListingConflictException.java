package dev.ipath.multumescu.listing.application;

public class ListingConflictException extends RuntimeException {
    public ListingConflictException(Throwable cause) {
        this("The operation conflicts with stored data.", cause);
    }

    public ListingConflictException(String message, Throwable cause) {
        super(message, cause);
    }
}
