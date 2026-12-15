package sysops.ticketing.ticket_queue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import sysops.ticketing.assignment.assign_expert.TicketAssignment;
import sysops.ticketing.assignment.assign_expert.TicketAssignmentRequest;
import sysops.ticketing.assignment.assign_expert.TicketAssignmentResult;

class TicketQueueTest {

    private final TicketQueueRepository repository = mock(TicketQueueRepository.class);
    private final TicketAssignment ticketAssignment = mock(TicketAssignment.class);
    private final TicketQueue queue = new TicketQueue(repository, ticketAssignment);

    private final QueuedTicket queued = new QueuedTicket(7L, "ab12cd34", "Ada", "ada@example.com",
            "Dallas", "TX", "Screen flickers", OffsetDateTime.parse("2026-09-11T10:15:30Z"));

    @Test
    void enqueuePersistsTheLocationTaggedMessage() {
        queue.enqueue(queued);

        verify(repository).insert(queued);
    }

    @Test
    void dispatchHandsTheMessageToAssignmentAndRemovesItWhenAssigned() {
        when(repository.findByTicketId(7L)).thenReturn(Optional.of(queued));
        when(ticketAssignment.assign(any())).thenReturn(TicketAssignmentResult.assigned(7L, 1L, "W. M. Richards"));

        Optional<TicketAssignmentResult> result = queue.dispatch(7L);

        assertThat(result).isPresent();
        assertThat(result.get().assigned()).isTrue();
        verify(ticketAssignment).assign(new TicketAssignmentRequest(
                7L, "ab12cd34", "Ada", "ada@example.com", "Dallas", "TX", "Screen flickers"));
        verify(repository).delete(7L);
    }

    @Test
    void dispatchKeepsTheMessageQueuedWhenNoExpertIsAvailable() {
        when(repository.findByTicketId(7L)).thenReturn(Optional.of(queued));
        when(ticketAssignment.assign(any())).thenReturn(TicketAssignmentResult.noExpertAvailable(7L, "Dallas", "TX"));

        Optional<TicketAssignmentResult> result = queue.dispatch(7L);

        assertThat(result).isPresent();
        assertThat(result.get().assigned()).isFalse();
        verify(repository, never()).delete(anyLong());
    }

    @Test
    void dispatchReturnsEmptyForTicketsNotOnTheQueue() {
        when(repository.findByTicketId(99L)).thenReturn(Optional.empty());

        assertThat(queue.dispatch(99L)).isEmpty();
        verify(ticketAssignment, never()).assign(any());
    }

    @Test
    void dispatchAllProcessesEveryQueuedTicketOldestFirst() {
        QueuedTicket second = new QueuedTicket(8L, "ef56gh78", "Bob", "bob@example.com",
                "Austin", "TX", "No power", OffsetDateTime.parse("2026-09-11T10:16:00Z"));
        when(repository.findAll()).thenReturn(List.of(queued, second));
        when(ticketAssignment.assign(any()))
                .thenReturn(TicketAssignmentResult.assigned(7L, 1L, "W. M. Richards"))
                .thenReturn(TicketAssignmentResult.noExpertAvailable(8L, "Austin", "TX"));

        List<TicketAssignmentResult> results = queue.dispatchAll();

        assertThat(results).extracting(TicketAssignmentResult::ticketId).containsExactly(7L, 8L);
        assertThat(results).extracting(TicketAssignmentResult::assigned).containsExactly(true, false);
        verify(repository).delete(7L);
        verify(repository, never()).delete(8L);
    }
}
