package sysops.ticketing.creation;

import java.time.OffsetDateTime;

/** A trouble ticket as listed by the Ticket Creation component. */
public record Ticket(
        long id,
        String customerId,
        String customerName,
        String description,
        String city,
        String state,
        String status,
        Long expertId,
        String expertName,
        OffsetDateTime createdAt,
        OffsetDateTime assignedAt,
        OffsetDateTime completedAt) {
}
