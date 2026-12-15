package sysops.ticketing.completion;

import java.time.OffsetDateTime;

/** The result of completing a ticket; also published as an application event once a ticket is completed. */
public record CompletedTicket(long ticketId, Long expertId, String status, OffsetDateTime completedAt) {
}
