package sysops.survey.response;

import java.time.OffsetDateTime;
import java.util.List;

/** A survey as presented to the customer who opened its link. */
public record SurveyForm(
        String token,
        long ticketId,
        String templateName,
        String customerName,
        String status,
        OffsetDateTime sentAt,
        OffsetDateTime submittedAt,
        List<Question> questions) {

    /** A snapshot question; {@code kind} is {@code RATING} (1 to 5) or {@code TEXT}. */
    public record Question(long id, int position, String prompt, String kind) {
    }
}
