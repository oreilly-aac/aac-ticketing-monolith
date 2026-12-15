package sysops.survey.invitation;

import java.time.OffsetDateTime;

/** A survey that has been created for a completed ticket and emailed to the customer. */
public record SentSurvey(long surveyId, String token, long ticketId, String customerEmail, String link,
                         OffsetDateTime sentAt) {
}
