package com.penultimate.sysops.ticket;

import java.time.Instant;

/** Read model of a trouble ticket. */
public record Ticket(
        long id,
        String customerId,
        String customerName,
        String description,
        String location,
        TicketStatus status,
        Long expertId,
        String expertName,
        Instant createdAt,
        Instant assignedAt,
        Instant completedAt) {
}
