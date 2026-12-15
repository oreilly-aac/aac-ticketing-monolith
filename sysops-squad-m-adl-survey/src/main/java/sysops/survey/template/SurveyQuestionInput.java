package sysops.survey.template;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** One question in a template payload. */
public record SurveyQuestionInput(
        @NotBlank @Size(max = 500) String prompt,
        @NotBlank @Pattern(regexp = "RATING|TEXT") String kind) {
}
