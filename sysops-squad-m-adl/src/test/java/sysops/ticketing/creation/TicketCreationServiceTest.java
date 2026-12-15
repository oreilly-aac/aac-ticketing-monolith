package sysops.ticketing.creation;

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
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import sysops.ticketing.ticket_queue.QueuedTicket;
import sysops.ticketing.ticket_queue.TicketQueue;

class TicketCreationServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-09-11T10:15:30Z"), ZoneOffset.UTC);

    private final TicketCreationRepository repository = mock(TicketCreationRepository.class);
    private final TicketQueue ticketQueue = mock(TicketQueue.class);
    private final TicketCreationService service = new TicketCreationService(repository, ticketQueue, CLOCK);

    @Test
    void createsTicketAndQueuesItTaggedWithCustomerLocation() {
        OffsetDateTime now = OffsetDateTime.now(CLOCK);
        when(repository.findCustomer("ab12cd34"))
                .thenReturn(Optional.of(new TicketCustomer("ab12cd34", "Ada", "ada@example.com", "Dallas", "TX")));
        when(repository.insertQueuedTicket(eq("ab12cd34"), anyString(), eq("Dallas"), eq("TX"), eq(now))).thenReturn(42L);
        Ticket stored = new Ticket(42L, "ab12cd34", "Ada", "Laptop will not boot", "Dallas", "TX", "QUEUED",
                null, null, now, null, null);
        when(repository.findById(42L)).thenReturn(Optional.of(stored));

        Optional<Ticket> ticket = service.createTicket(new CreateTicketRequest("ab12cd34", " Laptop will not boot "));

        assertThat(ticket).contains(stored);
        ArgumentCaptor<QueuedTicket> queued = ArgumentCaptor.forClass(QueuedTicket.class);
        verify(ticketQueue).enqueue(queued.capture());
        assertThat(queued.getValue()).isEqualTo(new QueuedTicket(
                42L, "ab12cd34", "Ada", "ada@example.com", "Dallas", "TX", "Laptop will not boot", now));
    }

    @Test
    void rejectsUnknownCustomerWithoutQueueing() {
        when(repository.findCustomer("nope")).thenReturn(Optional.empty());

        assertThat(service.createTicket(new CreateTicketRequest("nope", "Broken"))).isEmpty();

        verify(repository, never()).insertQueuedTicket(any(), any(), any(), any(), any());
        verify(ticketQueue, never()).enqueue(any());
        verify(repository, never()).findById(anyLong());
    }
}
