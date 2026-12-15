package sysops.survey.template;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

class SurveyTemplatesTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-09-11T12:00:00Z"), ZoneOffset.UTC);
    private static final OffsetDateTime NOW = OffsetDateTime.now(CLOCK);

    private final SurveyTemplateRepository repository = mock(SurveyTemplateRepository.class);
    private final SurveyTemplates templates = new SurveyTemplates(repository, CLOCK);

    private final SurveyTemplateInput input = new SurveyTemplateInput(" Follow-up ", List.of(
            new SurveyQuestionInput("How did we do?", "RATING"),
            new SurveyQuestionInput("Comments?", "TEXT")));

    @Test
    void firstTemplateCreatedBecomesTheDefault() {
        when(repository.findDefault()).thenReturn(Optional.empty());
        when(repository.insert("Follow-up", true, NOW)).thenReturn(5L);
        SurveyTemplate stored = template(5L, true);
        when(repository.findById(5L)).thenReturn(Optional.of(stored));

        assertThat(templates.create(input)).isEqualTo(stored);
        verify(repository).replaceQuestions(5L, input.questions());
    }

    @Test
    void laterTemplatesAreNotTheDefault() {
        when(repository.findDefault()).thenReturn(Optional.of(template(1L, true)));
        when(repository.insert("Follow-up", false, NOW)).thenReturn(6L);
        when(repository.findById(6L)).thenReturn(Optional.of(template(6L, false)));

        assertThat(templates.create(input).isDefault()).isFalse();
    }

    @Test
    void updateReplacesNameAndQuestions() {
        when(repository.updateName(5L, "Follow-up", NOW)).thenReturn(1);
        when(repository.findById(5L)).thenReturn(Optional.of(template(5L, false)));

        assertThat(templates.update(5L, input)).isPresent();
        verify(repository).replaceQuestions(5L, input.questions());
    }

    @Test
    void updateOfUnknownTemplateIsEmptyAndTouchesNoQuestions() {
        when(repository.updateName(eq(99L), anyString(), any())).thenReturn(0);

        assertThat(templates.update(99L, input)).isEmpty();
        verify(repository, never()).replaceQuestions(anyLong(), any());
    }

    @Test
    void makeDefaultRequiresAnExistingTemplate() {
        when(repository.exists(99L)).thenReturn(false);
        assertThat(templates.makeDefault(99L)).isEmpty();
        verify(repository, never()).setDefault(anyLong(), any());

        when(repository.exists(5L)).thenReturn(true);
        when(repository.findById(5L)).thenReturn(Optional.of(template(5L, true)));
        assertThat(templates.makeDefault(5L)).map(SurveyTemplate::isDefault).contains(true);
        verify(repository).setDefault(5L, NOW);
    }

    private static SurveyTemplate template(long id, boolean isDefault) {
        return new SurveyTemplate(id, "Follow-up", isDefault, NOW, NOW, List.of(
                new SurveyQuestion(10L, 1, "How did we do?", "RATING"),
                new SurveyQuestion(11L, 2, "Comments?", "TEXT")));
    }
}
