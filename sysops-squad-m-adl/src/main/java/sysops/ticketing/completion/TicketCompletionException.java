package sysops.ticketing.completion;

/** Raised when a ticket cannot be completed (unknown, or not in the ASSIGNED state). */
public class TicketCompletionException extends RuntimeException {

    private final boolean notFound;

    public TicketCompletionException(String message, boolean notFound) {
        super(message);
        this.notFound = notFound;
    }

    public boolean isNotFound() {
        return notFound;
    }
}
