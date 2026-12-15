package com.penultimate.sysops.ticket;

import java.util.List;

/** Public API of the ticket module. */
public interface TicketService {

    /** Files a ticket for the customer and places it on the work queue tagged with the customer's location. */
    Ticket create(CreateTicketRequest request);

    /** Returns the ticket or throws {@link com.penultimate.sysops.shared.NotFoundException}. */
    Ticket get(long id);

    /** All tickets, newest first. */
    List<Ticket> list();

    /** The work queue: queued tickets, oldest first. */
    List<Ticket> queue();

    /**
     * Assigns an available expert near the ticket's location, marks the expert
     * assigned, emails the customer and routes the ticket to the expert's device.
     * Throws {@link com.penultimate.sysops.shared.ConflictException} when the
     * ticket is not queued or no expert is available.
     */
    Ticket assign(long id);

    /** Marks the ticket complete and returns the expert to the available pool. */
    Ticket complete(long id);
}
