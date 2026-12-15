package sysops.survey.response;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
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

import sysops.survey.response.SurveyResponseException.Reason;
import sysops.survey.response.SurveyResponseRepository.SurveyRow;

class SurveyResponseTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-09-11T12:00:00Z"), ZoneOffset.UTC);
    private static final OffsetDateTime NOW = OffsetDateTime.now(CLOCK);

    private final SurveyResponseRepository repository = mock(SurveyResponseRepository.class);
    private final SurveyResponse response = new SurveyResponse(repository, CLOCK);

    private final SurveyRow sent = new SurveyRow(42L, "abc", 7L, "Post-support survey", "Ada", "ada@example.com",
            "SENT", NOW, null);
    private final SurveyRow submitted = new SurveyRow(42L, "abc", 7L, "Post-support survey", "Ada", "ada@example.com",
            "SUBMITTED", NOW, NOW);
    private final List<SurveyForm.Question> questions = List.of(
            new SurveyForm.Question(10L, 1, "How did we do?", "RATING"),
            new SurveyForm.Question(11L, 2, "Comments?", "TEXT"));

    @Test
    void opensTheSurveyBehindAToken() {
        when(repository.findByToken("abc")).thenReturn(Optional.of(sent));
        when(repository.findQuestions(42L)).thenReturn(questions);

        assertThat(response.open("abc")).map(SurveyForm::questions).contains(questions);
        assertThat(response.open("nope")).isEmpty();
    }

    @Test
    void storesOneAnswerPerQuestionAndMarksTheSurveySubmitted() {
        when(repository.findByToken("abc")).thenReturn(Optional.of(sent), Optional.of(submitted));
        when(repository.findQuestions(42L)).thenReturn(questions);
        when(repository.markSubmitted(42L, NOW)).thenReturn(1);
        List<SurveyResult.Answer> stored = List.of(
                new SurveyResult.Answer(10L, 1, "How did we do?", "RATING", 5, null),
                new SurveyResult.Answer(11L, 2, "Comments?", "TEXT", null, "Great"));
        when(repository.findAnswers(42L)).thenReturn(stored);

        SurveyResult result = response.submit("abc", new SurveySubmission(List.of(
                new SurveyAnswerInput(11L, null, " Great "),
                new SurveyAnswerInput(10L, 5, null))));

        verify(repository).insertAnswer(42L, 10L, 5, null);
        verify(repository).insertAnswer(42L, 11L, null, "Great");
        assertThat(result.status()).isEqualTo("SUBMITTED");
        assertThat(result.answers()).isEqualTo(stored);
    }

    @Test
    void rejectsASecondSubmission() {
        when(repository.findByToken("abc")).thenReturn(Optional.of(submitted));

        assertThatThrownBy(() -> response.submit("abc", new SurveySubmission(List.of(new SurveyAnswerInput(10L, 5, null)))))
                .isInstanceOf(SurveyResponseException.class)
                .extracting(e -> ((SurveyResponseException) e).getReason()).isEqualTo(Reason.ALREADY_SUBMITTED);
        verify(repository, never()).insertAnswer(anyLong(), anyLong(), any(), any());
    }

    @Test
    void rejectsUnknownTokens() {
        when(repository.findByToken("nope")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> response.submit("nope", new SurveySubmission(List.of(new SurveyAnswerInput(10L, 5, null)))))
                .isInstanceOf(SurveyResponseException.class)
                .extracting(e -> ((SurveyResponseException) e).getReason()).isEqualTo(Reason.NOT_FOUND);
    }

    @Test
    void rejectsAnswersThatDoNotFitTheSurvey() {
        when(repository.findByToken("abc")).thenReturn(Optional.of(sent));
        when(repository.findQuestions(42L)).thenReturn(questions);

        // missing question 11
        assertInvalid(new SurveySubmission(List.of(new SurveyAnswerInput(10L, 5, null))));
        // question 99 is not on this survey
        assertInvalid(new SurveySubmission(List.of(
                new SurveyAnswerInput(10L, 5, null), new SurveyAnswerInput(11L, null, ""), new SurveyAnswerInput(99L, 1, null))));
        // rating question without a rating
        assertInvalid(new SurveySubmission(List.of(
                new SurveyAnswerInput(10L, null, "five"), new SurveyAnswerInput(11L, null, ""))));
        // question answered twice
        assertInvalid(new SurveySubmission(List.of(
                new SurveyAnswerInput(10L, 5, null), new SurveyAnswerInput(10L, 4, null))));
        verify(repository, never()).markSubmitted(anyLong(), any());
    }

    private void assertInvalid(SurveySubmission submission) {
        assertThatThrownBy(() -> response.submit("abc", submission))
                .isInstanceOf(SurveyResponseException.class)
                .extracting(e -> ((SurveyResponseException) e).getReason()).isEqualTo(Reason.INVALID);
    }
}
