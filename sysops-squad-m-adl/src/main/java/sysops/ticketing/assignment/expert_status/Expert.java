package sysops.ticketing.assignment.expert_status;

/** A field expert and their current status. */
public record Expert(long id, String name, String email, String city, String state, ExpertAvailability status) {
}
