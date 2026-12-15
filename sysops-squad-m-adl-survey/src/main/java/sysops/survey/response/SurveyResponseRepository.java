package sysops.survey.response;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Persistence for the Survey Response component (surveys, survey_questions, survey_answers). */
@Repository
public class SurveyResponseRepository {

    private static final String SELECT_SURVEYS = """
            SELECT id, token, ticket_id, template_name, customer_name, customer_email, status, sent_at, submitted_at
            FROM surveys
            """;

    private final JdbcClient jdbc;

    public SurveyResponseRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<SurveyRow> findByToken(String token) {
        return jdbc.sql(SELECT_SURVEYS + " WHERE token = :token")
                .param("token", token)
                .query(SurveyRow.class)
                .optional();
    }

    /** Newest first. */
    public List<SurveyRow> findAll() {
        return jdbc.sql(SELECT_SURVEYS + " ORDER BY sent_at DESC, id DESC").query(SurveyRow.class).list();
    }

    public List<SurveyForm.Question> findQuestions(long surveyId) {
        return jdbc.sql("SELECT id, position, prompt, kind FROM survey_questions WHERE survey_id = :id ORDER BY position, id")
                .param("id", surveyId)
                .query(SurveyForm.Question.class)
                .list();
    }

    public List<SurveyResult.Answer> findAnswers(long surveyId) {
        return jdbc.sql("""
                SELECT q.id AS question_id, q.position, q.prompt, q.kind, a.rating, a.comment
                FROM survey_questions q
                JOIN survey_answers a ON a.question_id = q.id
                WHERE q.survey_id = :id
                ORDER BY q.position, q.id
                """)
                .param("id", surveyId)
                .query(SurveyResult.Answer.class)
                .list();
    }

    public void insertAnswer(long surveyId, long questionId, Integer rating, String comment) {
        jdbc.sql("""
                INSERT INTO survey_answers (survey_id, question_id, rating, comment)
                VALUES (:surveyId, :questionId, :rating, :comment)
                """)
                .param("surveyId", surveyId)
                .param("questionId", questionId)
                .param("rating", rating)
                .param("comment", comment)
                .update();
    }

    /** Returns the number of rows updated (0 when the survey was already submitted). */
    public int markSubmitted(long surveyId, OffsetDateTime submittedAt) {
        return jdbc.sql("""
                UPDATE surveys
                SET status = 'SUBMITTED', submitted_at = :submittedAt
                WHERE id = :id AND status = 'SENT'
                """)
                .param("id", surveyId)
                .param("submittedAt", submittedAt)
                .update();
    }

    public record SurveyRow(long id, String token, long ticketId, String templateName, String customerName,
                            String customerEmail, String status, OffsetDateTime sentAt, OffsetDateTime submittedAt) {
    }
}
