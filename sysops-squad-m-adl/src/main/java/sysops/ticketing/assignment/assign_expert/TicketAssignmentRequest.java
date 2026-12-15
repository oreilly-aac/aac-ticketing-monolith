package sysops.ticketing.assignment.assign_expert;

/**
 * The queue message handed to the Assignment subdomain. It carries the customer's location and
 * contact details so that assignment never has to reach into the Customer domain's data.
 */
public record TicketAssignmentRequest(
        long ticketId,
        String customerId,
        String customerName,
        String customerEmail,
        String city,
        String state,
        String description) {
}
