package sysops.ticketing.assignment.routing;

/** The ticket details pushed to the assigned expert's mobile device. */
public record RoutedTicket(
        long ticketId,
        long expertId,
        String expertName,
        String expertEmail,
        String customerName,
        String city,
        String state,
        String description) {
}
