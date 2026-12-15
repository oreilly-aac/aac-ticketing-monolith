package sysops.survey.template;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

/** Persistence for the Survey Template component (survey_templates and survey_template_questions). */
@Repository
public class SurveyTemplateRepository {

    private static final String SELECT_TEMPLATES =
            "SELECT id, name, is_default, created_at, updated_at FROM survey_templates";

    private final JdbcClient jdbc;

    public SurveyTemplateRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Default first, then alphabetically. */
    public List<SurveyTemplate> findAll() {
        return jdbc.sql(SELECT_TEMPLATES + " ORDER BY is_default DESC, name, id")
                .query(TemplateRow.class)
                .list()
                .stream()
                .map(this::withQuestions)
                .toList();
    }

    public Optional<SurveyTemplate> findById(long id) {
        return jdbc.sql(SELECT_TEMPLATES + " WHERE id = :id")
                .param("id", id)
                .query(TemplateRow.class)
                .optional()
                .map(this::withQuestions);
    }

    public Optional<SurveyTemplate> findDefault() {
        return jdbc.sql(SELECT_TEMPLATES + " WHERE is_default = TRUE ORDER BY id")
                .query(TemplateRow.class)
                .optional()
                .map(this::withQuestions);
    }

    public boolean exists(long id) {
        return jdbc.sql("SELECT COUNT(*) FROM survey_templates WHERE id = :id")
                .param("id", id)
                .query(Long.class)
                .single() > 0;
    }

    public long insert(String name, boolean isDefault, OffsetDateTime now) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.sql("""
                INSERT INTO survey_templates (name, is_default, created_at, updated_at)
                VALUES (:name, :isDefault, :now, :now)
                """)
                .param("name", name)
                .param("isDefault", isDefault)
                .param("now", now)
                .update(keys, "id");
        Number key = keys.getKey();
        if (key == null) {
            throw new IllegalStateException("Database did not return a survey template id");
        }
        return key.longValue();
    }

    /** Returns the number of rows updated (0 when the template does not exist). */
    public int updateName(long id, String name, OffsetDateTime now) {
        return jdbc.sql("UPDATE survey_templates SET name = :name, updated_at = :now WHERE id = :id")
                .param("id", id)
                .param("name", name)
                .param("now", now)
                .update();
    }

    public void replaceQuestions(long templateId, List<SurveyQuestionInput> questions) {
        jdbc.sql("DELETE FROM survey_template_questions WHERE template_id = :id").param("id", templateId).update();
        int position = 1;
        for (SurveyQuestionInput question : questions) {
            jdbc.sql("""
                    INSERT INTO survey_template_questions (template_id, position, prompt, kind)
                    VALUES (:templateId, :position, :prompt, :kind)
                    """)
                    .param("templateId", templateId)
                    .param("position", position++)
                    .param("prompt", question.prompt().trim())
                    .param("kind", question.kind())
                    .update();
        }
    }

    /** Makes {@code id} the only default template. */
    public void setDefault(long id, OffsetDateTime now) {
        jdbc.sql("UPDATE survey_templates SET is_default = FALSE WHERE is_default = TRUE AND id <> :id")
                .param("id", id)
                .update();
        jdbc.sql("UPDATE survey_templates SET is_default = TRUE, updated_at = :now WHERE id = :id")
                .param("id", id)
                .param("now", now)
                .update();
    }

    private SurveyTemplate withQuestions(TemplateRow row) {
        List<SurveyQuestion> questions = jdbc.sql("""
                SELECT id, position, prompt, kind FROM survey_template_questions
                WHERE template_id = :id ORDER BY position, id
                """)
                .param("id", row.id())
                .query(SurveyQuestion.class)
                .list();
        return new SurveyTemplate(row.id(), row.name(), row.isDefault(), row.createdAt(), row.updatedAt(), questions);
    }

    public record TemplateRow(long id, String name, boolean isDefault, OffsetDateTime createdAt, OffsetDateTime updatedAt) {
    }
}
