package sysops.survey.response;

import java.time.OffsetDateTime;
import java.util.List;

/** A sent survey with whatever the customer answered, as listed for support managers. */
public record SurveyResult(
        long id,
        String token,
        long ticketId,
        String templateName,
        String customerName,
        String customerEmail,
        String status,
        OffsetDateTime sentAt,
        OffsetDateTime submittedAt,
        List<Answer> answers) {

    /** One answered question; {@code rating} is set for RATING questions, {@code comment} for TEXT ones. */
    public record Answer(long questionId, int position, String prompt, String kind, Integer rating, String comment) {
    }
}
