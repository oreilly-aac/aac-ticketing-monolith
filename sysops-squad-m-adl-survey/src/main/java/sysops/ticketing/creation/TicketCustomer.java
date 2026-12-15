package sysops.ticketing.creation;

/** The customer facts Ticket Creation copies onto the queue message. */
public record TicketCustomer(String id, String name, String email, String city, String state) {
}
