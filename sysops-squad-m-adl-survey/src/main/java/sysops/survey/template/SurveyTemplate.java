package sysops.survey.template;

import java.time.OffsetDateTime;
import java.util.List;

/** A reusable survey template: a named, ordered set of questions. One template is the default. */
public record SurveyTemplate(
        long id,
        String name,
        boolean isDefault,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        List<SurveyQuestion> questions) {
}
