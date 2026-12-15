package sysops.survey.response;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** One answer in a submission: a 1 to 5 rating for RATING questions, free text for TEXT questions. */
public record SurveyAnswerInput(
        @NotNull Long questionId,
        @Min(1) @Max(5) Integer rating,
        @Size(max = 2000) String comment) {
}
