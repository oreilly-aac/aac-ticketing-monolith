package sysops.ticketing.completion;

import java.time.OffsetDateTime;

/** The result of completing a ticket. */
public record CompletedTicket(long ticketId, Long expertId, String status, OffsetDateTime completedAt) {
}
