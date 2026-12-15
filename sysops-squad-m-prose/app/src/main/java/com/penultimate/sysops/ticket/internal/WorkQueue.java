package com.penultimate.sysops.ticket.internal;

import com.penultimate.sysops.ticket.TicketStatus;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * The work queue of tickets waiting for an expert. It is backed by the tickets
 * table (status QUEUED, ordered by creation time) so it survives restarts and
 * is shared by every instance of the monolith.
 */
@Component
class WorkQueue {

    private final TicketRepository tickets;

    WorkQueue(TicketRepository tickets) {
        this.tickets = tickets;
    }

    /** Places the ticket on the queue. The location tag is already set on the ticket. */
    TicketEntity enqueue(TicketEntity ticket) {
        return tickets.save(ticket);
    }

    /** Queued tickets, oldest first. */
    List<TicketEntity> pending() {
        return tickets.findByStatusOrderByCreatedAtAscIdAsc(TicketStatus.QUEUED);
    }
}
