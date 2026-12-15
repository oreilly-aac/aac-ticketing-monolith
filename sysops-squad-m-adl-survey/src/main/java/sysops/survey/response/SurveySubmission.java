package sysops.survey.response;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

/** Payload of a customer's completed survey. */
public record SurveySubmission(@NotEmpty List<@Valid SurveyAnswerInput> answers) {
}
