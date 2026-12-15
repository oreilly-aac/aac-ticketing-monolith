package com.penultimate.sysops.ticket.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.penultimate.sysops.customer.Customer;
import com.penultimate.sysops.customer.CustomerService;
import com.penultimate.sysops.expert.Expert;
import com.penultimate.sysops.expert.ExpertService;
import com.penultimate.sysops.expert.ExpertStatus;
import com.penultimate.sysops.notification.EmailMessage;
import com.penultimate.sysops.notification.NotificationKind;
import com.penultimate.sysops.notification.NotificationService;
import com.penultimate.sysops.shared.ConflictException;
import com.penultimate.sysops.ticket.CreateTicketRequest;
import com.penultimate.sysops.ticket.TicketStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class DefaultTicketServiceTest {

    private static final Instant NOW = Instant.parse("2026-09-11T12:00:00Z");
    private static final Customer ADA = new Customer("abcd1234", "Ada Lovelace", "Atlanta", "GA", "ada@example.com", NOW, NOW);
    private static final Expert RICHARDS = new Expert(1L, "W. M. Richards", "wmrichards1@gmail.com", "Atlanta", "GA",
            ExpertStatus.AVAILABLE, NOW);

    @Mock
    private TicketRepository repository;
    @Mock
    private CustomerService customers;
    @Mock
    private ExpertService experts;
    @Mock
    private NotificationService notifications;

    private DefaultTicketService service;

    @BeforeEach
    void setUp() {
        service = new DefaultTicketService(repository, new WorkQueue(repository), customers, experts, notifications,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void createPlacesTicketOnQueueTaggedWithCustomerLocation() {
        when(customers.get("abcd1234")).thenReturn(ADA);
        when(repository.save(any())).thenAnswer(invocation -> withId(invocation.getArgument(0), 10L));

        var ticket = service.create(new CreateTicketRequest("abcd1234", "  Router keeps rebooting  "));

        assertThat(ticket.id()).isEqualTo(10L);
        assertThat(ticket.status()).isEqualTo(TicketStatus.QUEUED);
        assertThat(ticket.location()).isEqualTo("Atlanta, GA");
        assertThat(ticket.customerName()).isEqualTo("Ada Lovelace");
        assertThat(ticket.description()).isEqualTo("Router keeps rebooting");
        assertThat(ticket.expertId()).isNull();
        assertThat(ticket.createdAt()).isEqualTo(NOW);
    }

    @Test
    void assignMatchesExpertByLocationNotifiesCustomerAndRoutesToExpert() {
        var queued = queuedTicket(10L);
        when(repository.findById(10L)).thenReturn(Optional.of(queued));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(experts.findAvailableNear("Atlanta", "GA")).thenReturn(Optional.of(RICHARDS));
        when(customers.get("abcd1234")).thenReturn(ADA);

        var ticket = service.assign(10L);

        assertThat(ticket.status()).isEqualTo(TicketStatus.ASSIGNED);
        assertThat(ticket.expertId()).isEqualTo(1L);
        assertThat(ticket.expertName()).isEqualTo("W. M. Richards");
        assertThat(ticket.assignedAt()).isEqualTo(NOW);
        verify(experts).updateStatus(1L, ExpertStatus.ASSIGNED);

        var emails = ArgumentCaptor.forClass(EmailMessage.class);
        verify(notifications, org.mockito.Mockito.times(2)).send(emails.capture());
        var customerEmail = emails.getAllValues().get(0);
        var expertEmail = emails.getAllValues().get(1);

        assertThat(customerEmail.kind()).isEqualTo(NotificationKind.CUSTOMER_ASSIGNED);
        assertThat(customerEmail.recipient()).isEqualTo("ada@example.com");
        assertThat(customerEmail.ticketId()).isEqualTo(10L);
        assertThat(customerEmail.body()).contains("W. M. Richards").contains("#10");

        assertThat(expertEmail.kind()).isEqualTo(NotificationKind.TICKET_ROUTED);
        assertThat(expertEmail.recipient()).isEqualTo("wmrichards1@gmail.com");
        assertThat(expertEmail.body()).contains("Atlanta, GA").contains("Router keeps rebooting");
    }

    @Test
    void assignFailsWhenNoExpertIsAvailable() {
        when(repository.findById(10L)).thenReturn(Optional.of(queuedTicket(10L)));
        when(experts.findAvailableNear("Atlanta", "GA")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.assign(10L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("No available expert near Atlanta, GA");

        verify(experts, never()).updateStatus(any(Long.class), any());
        verify(notifications, never()).send(any());
    }

    @Test
    void assignRejectsTicketsThatAreNotQueued() {
        var assigned = queuedTicket(10L);
        assigned.assign(1L, "W. M. Richards", NOW);
        when(repository.findById(10L)).thenReturn(Optional.of(assigned));

        assertThatThrownBy(() -> service.assign(10L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("ASSIGNED");
    }

    @Test
    void completeMarksTicketDoneAndFreesTheExpert() {
        var assigned = queuedTicket(10L);
        assigned.assign(1L, "W. M. Richards", NOW.minusSeconds(600));
        when(repository.findById(10L)).thenReturn(Optional.of(assigned));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var ticket = service.complete(10L);

        assertThat(ticket.status()).isEqualTo(TicketStatus.COMPLETED);
        assertThat(ticket.completedAt()).isEqualTo(NOW);
        verify(experts).updateStatus(1L, ExpertStatus.AVAILABLE);
    }

    @Test
    void completeRejectsQueuedTickets() {
        when(repository.findById(10L)).thenReturn(Optional.of(queuedTicket(10L)));

        assertThatThrownBy(() -> service.complete(10L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("QUEUED");
        verify(experts, never()).updateStatus(any(Long.class), any());
    }

    private static TicketEntity queuedTicket(long id) {
        var entity = new TicketEntity(ADA.id(), ADA.name(), "Router keeps rebooting", ADA.city(), ADA.state(),
                ADA.location(), NOW.minusSeconds(60));
        return withId(entity, id);
    }

    private static TicketEntity withId(TicketEntity entity, long id) {
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }
}
