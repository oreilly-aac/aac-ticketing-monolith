package sysops.survey.invitation;

/**
 * The facts about a completed ticket that a survey invitation needs. Read once from the tickets and
 * customers tables; the Survey domain never depends on the Customer domain's code.
 */
public record SurveyRecipient(long ticketId, String customerName, String customerEmail, String description) {
}
