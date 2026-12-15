package sysops.survey.response;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import sysops.survey.response.SurveyResponseException.Reason;
import sysops.survey.response.SurveyResponseRepository.SurveyRow;

/**
 * The customer's side of a survey: serves the questions behind an emailed link, accepts one
 * submission per survey and stores the answers. Also lists the results for support managers.
 */
@Service
public class SurveyResponse {

    private static final Logger log = LoggerFactory.getLogger(SurveyResponse.class);

    private final SurveyResponseRepository repository;
    private final Clock clock;

    @Autowired
    public SurveyResponse(SurveyResponseRepository repository) {
        this(repository, Clock.systemUTC());
    }

    SurveyResponse(SurveyResponseRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    /** The survey behind a link; empty when the token is unknown. */
    @Transactional(readOnly = true)
    public Optional<SurveyForm> open(String token) {
        return repository.findByToken(token).map(this::toForm);
    }

    /** Stores the customer's answers. Each question must be answered exactly once, in the way its kind requires. */
    @Transactional
    public SurveyResult submit(String token, SurveySubmission submission) {
        SurveyRow survey = repository.findByToken(token)
                .orElseThrow(() -> new SurveyResponseException("Survey not found", Reason.NOT_FOUND));
        if (!"SENT".equals(survey.status())) {
            throw new SurveyResponseException("Survey for ticket " + survey.ticketId() + " was already submitted",
                    Reason.ALREADY_SUBMITTED);
        }
        List<SurveyForm.Question> questions = repository.findQuestions(survey.id());
        Map<Long, SurveyAnswerInput> answers = indexByQuestion(submission, questions);

        for (SurveyForm.Question question : questions) {
            SurveyAnswerInput answer = answers.get(question.id());
            if ("RATING".equals(question.kind())) {
                if (answer.rating() == null) {
                    throw new SurveyResponseException("Question " + question.position() + " needs a rating from 1 to 5",
                            Reason.INVALID);
                }
                repository.insertAnswer(survey.id(), question.id(), answer.rating(), null);
            } else {
                String comment = answer.comment() == null ? "" : answer.comment().trim();
                repository.insertAnswer(survey.id(), question.id(), null, comment);
            }
        }
        OffsetDateTime submittedAt = OffsetDateTime.now(clock);
        if (repository.markSubmitted(survey.id(), submittedAt) == 0) {
            throw new SurveyResponseException("Survey for ticket " + survey.ticketId() + " was already submitted",
                    Reason.ALREADY_SUBMITTED);
        }
        log.info("Stored {} answers for survey {} (ticket {})", questions.size(), survey.id(), survey.ticketId());
        return toResult(repository.findByToken(token).orElseThrow());
    }

    /** Every sent survey, newest first, with the answers of the submitted ones. */
    @Transactional(readOnly = true)
    public List<SurveyResult> listResults() {
        return repository.findAll().stream().map(this::toResult).toList();
    }

    private static Map<Long, SurveyAnswerInput> indexByQuestion(SurveySubmission submission,
                                                                 List<SurveyForm.Question> questions) {
        Map<Long, SurveyAnswerInput> byQuestion = new HashMap<>();
        for (SurveyAnswerInput answer : submission.answers()) {
            if (byQuestion.put(answer.questionId(), answer) != null) {
                throw new SurveyResponseException("Question " + answer.questionId() + " was answered twice", Reason.INVALID);
            }
        }
        for (SurveyForm.Question question : questions) {
            if (!byQuestion.containsKey(question.id())) {
                throw new SurveyResponseException("Question " + question.position() + " was not answered", Reason.INVALID);
            }
        }
        if (byQuestion.size() != questions.size()) {
            throw new SurveyResponseException("The submission answers questions that are not on this survey",
                    Reason.INVALID);
        }
        return byQuestion;
    }

    private SurveyForm toForm(SurveyRow row) {
        return new SurveyForm(row.token(), row.ticketId(), row.templateName(), row.customerName(), row.status(),
                row.sentAt(), row.submittedAt(), repository.findQuestions(row.id()));
    }

    private SurveyResult toResult(SurveyRow row) {
        return new SurveyResult(row.id(), row.token(), row.ticketId(), row.templateName(), row.customerName(),
                row.customerEmail(), row.status(), row.sentAt(), row.submittedAt(), repository.findAnswers(row.id()));
    }
}
