package sysops.survey.invitation;

import java.time.OffsetDateTime;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import sysops.survey.template.SurveyQuestion;

/** Persistence for the Survey Invitation component (surveys and the snapshot in survey_questions). */
@Repository
public class SurveyInvitationRepository {

    private final JdbcClient jdbc;

    public SurveyInvitationRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Read-only lookup of who the survey for a ticket goes to. */
    public Optional<SurveyRecipient> findRecipient(long ticketId) {
        return jdbc.sql("""
                SELECT t.id AS ticket_id, c.name AS customer_name, c.email AS customer_email, t.description
                FROM tickets t
                JOIN customers c ON c.id = t.customer_id
                WHERE t.id = :id
                """)
                .param("id", ticketId)
                .query(SurveyRecipient.class)
                .optional();
    }

    public boolean existsForTicket(long ticketId) {
        return jdbc.sql("SELECT COUNT(*) FROM surveys WHERE ticket_id = :ticketId")
                .param("ticketId", ticketId)
                .query(Long.class)
                .single() > 0;
    }

    public boolean tokenExists(String token) {
        return jdbc.sql("SELECT COUNT(*) FROM surveys WHERE token = :token")
                .param("token", token)
                .query(Long.class)
                .single() > 0;
    }

    public long insertSurvey(String token, SurveyRecipient recipient, long templateId, String templateName,
                             OffsetDateTime sentAt) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.sql("""
                INSERT INTO surveys (token, ticket_id, template_id, template_name, customer_name, customer_email,
                                     status, sent_at)
                VALUES (:token, :ticketId, :templateId, :templateName, :customerName, :customerEmail, 'SENT', :sentAt)
                """)
                .param("token", token)
                .param("ticketId", recipient.ticketId())
                .param("templateId", templateId)
                .param("templateName", templateName)
                .param("customerName", recipient.customerName())
                .param("customerEmail", recipient.customerEmail())
                .param("sentAt", sentAt)
                .update(keys, "id");
        Number key = keys.getKey();
        if (key == null) {
            throw new IllegalStateException("Database did not return a survey id");
        }
        return key.longValue();
    }

    /** Copies a template question onto the survey so later template edits do not change this survey. */
    public void insertQuestion(long surveyId, SurveyQuestion question) {
        jdbc.sql("""
                INSERT INTO survey_questions (survey_id, position, prompt, kind)
                VALUES (:surveyId, :position, :prompt, :kind)
                """)
                .param("surveyId", surveyId)
                .param("position", question.position())
                .param("prompt", question.prompt())
                .param("kind", question.kind())
                .update();
    }
}
