package sysops.survey.template;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

/** Payload for creating a template or replacing an existing template's name and questions. */
public record SurveyTemplateInput(
        @NotBlank @Size(max = 120) String name,
        @NotEmpty @Size(max = 50) List<@Valid SurveyQuestionInput> questions) {
}
