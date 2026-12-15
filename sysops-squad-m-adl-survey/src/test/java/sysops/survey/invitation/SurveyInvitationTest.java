package sysops.survey.invitation;

import static org.assertj.core.api.Assertions.assertThat;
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
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import sysops.survey.template.SurveyQuestion;
import sysops.survey.template.SurveyTemplate;
import sysops.survey.template.SurveyTemplates;
import sysops.ticketing.completion.CompletedTicket;

class SurveyInvitationTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-09-11T12:00:00Z"), ZoneOffset.UTC);
    private static final OffsetDateTime NOW = OffsetDateTime.now(CLOCK);

    private final SurveyInvitationRepository repository = mock(SurveyInvitationRepository.class);
    private final SurveyTemplates templates = mock(SurveyTemplates.class);
    private final SurveyTokenGenerator tokenGenerator = mock(SurveyTokenGenerator.class);
    private final JavaMailSender mailSender = mock(JavaMailSender.class);
    private final SurveyInvitation invitation = new SurveyInvitation(
            repository, templates, tokenGenerator, mailSender, "support@example.com", "http://sysops.example/", CLOCK);

    private final SurveyRecipient ada = new SurveyRecipient(7L, "Ada", "ada@example.com", "Screen flickers");
    private final SurveyTemplate template = new SurveyTemplate(1L, "Post-support survey", true, NOW, NOW, List.of(
            new SurveyQuestion(10L, 1, "How did we do?", "RATING"),
            new SurveyQuestion(11L, 2, "Comments?", "TEXT")));

    @Test
    void completedTicketGetsASurveyBuiltFromTheDefaultTemplateAndAnEmailedLink() {
        when(repository.findRecipient(7L)).thenReturn(Optional.of(ada));
        when(repository.existsForTicket(7L)).thenReturn(false);
        when(templates.findDefaultTemplate()).thenReturn(Optional.of(template));
        when(tokenGenerator.next()).thenReturn("abc123");
        when(repository.tokenExists("abc123")).thenReturn(false);
        when(repository.insertSurvey("abc123", ada, 1L, "Post-support survey", NOW)).thenReturn(42L);

        invitation.onTicketCompleted(new CompletedTicket(7L, 1L, "COMPLETED", NOW));

        verify(repository).insertQuestion(42L, template.questions().get(0));
        verify(repository).insertQuestion(42L, template.questions().get(1));
        ArgumentCaptor<SimpleMailMessage> sent = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(sent.capture());
        SimpleMailMessage message = sent.getValue();
        assertThat(message.getFrom()).isEqualTo("support@example.com");
        assertThat(message.getTo()).containsExactly("ada@example.com");
        assertThat(message.getSubject()).contains("#7");
        assertThat(message.getText()).contains("Ada").contains("http://sysops.example/survey/abc123");
    }

    @Test
    void sendReturnsTheSurveyAndRetriesTokenCollisions() {
        when(repository.findRecipient(7L)).thenReturn(Optional.of(ada));
        when(templates.findDefaultTemplate()).thenReturn(Optional.of(template));
        when(tokenGenerator.next()).thenReturn("taken", "fresh");
        when(repository.tokenExists("taken")).thenReturn(true);
        when(repository.tokenExists("fresh")).thenReturn(false);
        when(repository.insertSurvey("fresh", ada, 1L, "Post-support survey", NOW)).thenReturn(42L);

        Optional<SentSurvey> sent = invitation.send(7L);

        assertThat(sent).contains(new SentSurvey(42L, "fresh", 7L, "ada@example.com",
                "http://sysops.example/survey/fresh", NOW));
    }

    @Test
    void ticketThatAlreadyHasASurveyIsNotSurveyedAgain() {
        when(repository.findRecipient(7L)).thenReturn(Optional.of(ada));
        when(repository.existsForTicket(7L)).thenReturn(true);

        assertThat(invitation.send(7L)).isEmpty();
        verify(repository, never()).insertSurvey(any(), any(), anyLong(), any(), any());
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void nothingIsSentWithoutADefaultTemplate() {
        when(repository.findRecipient(7L)).thenReturn(Optional.of(ada));
        when(templates.findDefaultTemplate()).thenReturn(Optional.empty());

        assertThat(invitation.send(7L)).isEmpty();
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void unknownTicketIsIgnored() {
        when(repository.findRecipient(99L)).thenReturn(Optional.empty());

        assertThat(invitation.send(99L)).isEmpty();
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void tokenIsThirtyTwoHexCharacters() {
        assertThat(new SurveyTokenGenerator().next()).hasSize(SurveyTokenGenerator.LENGTH).matches("[0-9a-f]{32}");
    }
}
