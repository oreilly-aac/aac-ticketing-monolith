package sysops.ticketing.completion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import sysops.ticketing.assignment.expert_status.ExpertStatus;
import sysops.ticketing.completion.TicketCompletionRepository.TicketState;

class TicketCompletionTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-09-11T12:00:00Z"), ZoneOffset.UTC);

    private final TicketCompletionRepository repository = mock(TicketCompletionRepository.class);
    private final ExpertStatus expertStatus = mock(ExpertStatus.class);
    private final TicketCompletion completion = new TicketCompletion(repository, expertStatus, CLOCK);

    @Test
    void completesAssignedTicketAndReleasesExpert() {
        when(repository.findState(7L)).thenReturn(Optional.of(new TicketState(7L, "ASSIGNED", 1L)));
        when(repository.markCompleted(7L, OffsetDateTime.now(CLOCK))).thenReturn(1);

        CompletedTicket completed = completion.complete(7L);

        assertThat(completed).isEqualTo(new CompletedTicket(7L, 1L, "COMPLETED", OffsetDateTime.now(CLOCK)));
        verify(expertStatus).markAvailable(1L);
    }

    @Test
    void rejectsTicketsThatAreNotAssigned() {
        when(repository.findState(7L)).thenReturn(Optional.of(new TicketState(7L, "QUEUED", null)));

        assertThatThrownBy(() -> completion.complete(7L))
                .isInstanceOf(TicketCompletionException.class)
                .hasMessageContaining("QUEUED")
                .extracting(e -> ((TicketCompletionException) e).isNotFound()).isEqualTo(false);
        verify(expertStatus, never()).markAvailable(anyLong());
    }

    @Test
    void reportsUnknownTicketsAsNotFound() {
        when(repository.findState(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> completion.complete(99L))
                .isInstanceOf(TicketCompletionException.class)
                .extracting(e -> ((TicketCompletionException) e).isNotFound()).isEqualTo(true);
    }
}
