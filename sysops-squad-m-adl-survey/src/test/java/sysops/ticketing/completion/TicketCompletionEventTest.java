package sysops.ticketing.completion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import sysops.ticketing.assignment.expert_status.ExpertStatus;
import sysops.ticketing.completion.TicketCompletionRepository.TicketState;

class TicketCompletionEventTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-09-11T12:00:00Z"), ZoneOffset.UTC);

    private final TicketCompletionRepository repository = mock(TicketCompletionRepository.class);
    private final ExpertStatus expertStatus = mock(ExpertStatus.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final TicketCompletion completion = new TicketCompletion(repository, expertStatus, CLOCK, events);

    @Test
    void publishesTheCompletedTicketAsAnEvent() {
        when(repository.findState(7L)).thenReturn(Optional.of(new TicketState(7L, "ASSIGNED", 1L)));
        when(repository.markCompleted(7L, OffsetDateTime.now(CLOCK))).thenReturn(1);

        CompletedTicket completed = completion.complete(7L);

        ArgumentCaptor<Object> published = ArgumentCaptor.forClass(Object.class);
        verify(events).publishEvent(published.capture());
        assertThat(published.getValue()).isEqualTo(completed);
    }
}
