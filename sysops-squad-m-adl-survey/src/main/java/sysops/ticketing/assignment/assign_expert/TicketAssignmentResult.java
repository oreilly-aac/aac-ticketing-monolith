package sysops.ticketing.assignment.assign_expert;

/** Outcome of an assignment attempt. */
public record TicketAssignmentResult(long ticketId, boolean assigned, Long expertId, String expertName, String message) {

    public static TicketAssignmentResult assigned(long ticketId, long expertId, String expertName) {
        return new TicketAssignmentResult(ticketId, true, expertId, expertName,
                "Ticket " + ticketId + " assigned to expert " + expertName + " (ID " + expertId + ")");
    }

    public static TicketAssignmentResult noExpertAvailable(long ticketId, String city, String state) {
        return new TicketAssignmentResult(ticketId, false, null, null,
                "No available expert for " + city + ", " + state + "; ticket " + ticketId + " stays on the queue");
    }
}
