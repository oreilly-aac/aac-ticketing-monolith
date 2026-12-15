package sysops.ticketing.ticket_queue;

import java.time.OffsetDateTime;

/**
 * The work-queue message. It is tagged with the customer's location (city and state) and carries
 * the customer's contact details so downstream assignment never needs the Customer domain.
 */
public record QueuedTicket(
        long ticketId,
        String customerId,
        String customerName,
        String customerEmail,
        String city,
        String state,
        String description,
        OffsetDateTime enqueuedAt) {
}
