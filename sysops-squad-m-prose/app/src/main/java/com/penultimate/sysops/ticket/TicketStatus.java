package com.penultimate.sysops.ticket;

/** Lifecycle of a trouble ticket. */
public enum TicketStatus {
    /** On the work queue, tagged with the customer's location, waiting for an expert. */
    QUEUED,
    /** An expert has been assigned and the ticket routed to their device. */
    ASSIGNED,
    /** Work is done. */
    COMPLETED
}
