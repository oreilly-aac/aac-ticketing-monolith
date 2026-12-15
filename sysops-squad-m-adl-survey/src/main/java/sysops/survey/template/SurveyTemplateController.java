package sysops.survey.template;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** REST API of the Survey Template component. */
@RestController
@RequestMapping("/api/survey-templates")
public class SurveyTemplateController {

    private final SurveyTemplates templates;

    public SurveyTemplateController(SurveyTemplates templates) {
        this.templates = templates;
    }

    @GetMapping
    public List<SurveyTemplate> list() {
        return templates.listTemplates();
    }

    @GetMapping("/{templateId}")
    public SurveyTemplate get(@PathVariable long templateId) {
        return templates.findTemplate(templateId).orElseThrow(() -> notFound(templateId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SurveyTemplate create(@Valid @RequestBody SurveyTemplateInput input) {
        return templates.create(input);
    }

    @PutMapping("/{templateId}")
    public SurveyTemplate update(@PathVariable long templateId, @Valid @RequestBody SurveyTemplateInput input) {
        return templates.update(templateId, input).orElseThrow(() -> notFound(templateId));
    }

    @PostMapping("/{templateId}/default")
    public SurveyTemplate makeDefault(@PathVariable long templateId) {
        return templates.makeDefault(templateId).orElseThrow(() -> notFound(templateId));
    }

    private static ResponseStatusException notFound(long templateId) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Survey template " + templateId + " not found");
    }
}
