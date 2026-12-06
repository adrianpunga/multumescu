package dev.ipath.multumescu.reservation;

public class ReservationRequestException extends RuntimeException {
    public enum Reason { INVALID, NOT_FOUND, FORBIDDEN, CONFLICT }

    private final Reason reason;

    public ReservationRequestException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
