package sysops.survey.response;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** REST API of the Survey Response component: the customer's survey link and the results list. */
@RestController
@RequestMapping("/api/surveys")
public class SurveyResponseController {

    private final SurveyResponse surveyResponse;

    public SurveyResponseController(SurveyResponse surveyResponse) {
        this.surveyResponse = surveyResponse;
    }

    @GetMapping
    public List<SurveyResult> results() {
        return surveyResponse.listResults();
    }

    @GetMapping("/{token}")
    public SurveyForm open(@PathVariable String token) {
        return surveyResponse.open(token).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Survey not found"));
    }

    /** 200 with the stored result, 404 unknown token, 409 already submitted, 400 answers that do not fit. */
    @PostMapping("/{token}/answers")
    public SurveyResult submit(@PathVariable String token, @Valid @RequestBody SurveySubmission submission) {
        try {
            return surveyResponse.submit(token, submission);
        } catch (SurveyResponseException e) {
            HttpStatus status = switch (e.getReason()) {
                case NOT_FOUND -> HttpStatus.NOT_FOUND;
                case ALREADY_SUBMITTED -> HttpStatus.CONFLICT;
                case INVALID -> HttpStatus.BAD_REQUEST;
            };
            throw new ResponseStatusException(status, e.getMessage(), e);
        }
    }
}
