package sysops.ticketing.assignment.assign_expert;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import sysops.ticketing.assignment.customer_notification.CustomerNotification;
import sysops.ticketing.assignment.customer_notification.ExpertAssignedNotification;
import sysops.ticketing.assignment.expert_status.Expert;
import sysops.ticketing.assignment.expert_status.ExpertAvailability;
import sysops.ticketing.assignment.expert_status.ExpertStatus;
import sysops.ticketing.assignment.routing.RoutedTicket;
import sysops.ticketing.assignment.routing.TicketRouting;

class TicketAssignmentTest {

    private final TicketAssignmentRepository repository = mock(TicketAssignmentRepository.class);
    private final ExpertStatus expertStatus = mock(ExpertStatus.class);
    private final CustomerNotification customerNotification = mock(CustomerNotification.class);
    private final TicketRouting ticketRouting = mock(TicketRouting.class);
    private final TicketAssignment assignment =
            new TicketAssignment(repository, expertStatus, customerNotification, ticketRouting);

    private final TicketAssignmentRequest request = new TicketAssignmentRequest(
            7L, "ab12cd34", "Ada", "ada@example.com", "Dallas", "TX", "Screen flickers");
    private final Expert richards = new Expert(1L, "W. M. Richards", "wmrichards1@gmail.com", "Dallas", "TX",
            ExpertAvailability.AVAILABLE);

    @Test
    void assignsMatchingExpertNotifiesCustomerRoutesTicketAndMarksExpertAssigned() {
        when(expertStatus.findAvailableExpert("Dallas", "TX")).thenReturn(Optional.of(richards));
        when(repository.markAssigned(7L, 1L)).thenReturn(1);

        TicketAssignmentResult result = assignment.assign(request);

        assertThat(result.assigned()).isTrue();
        assertThat(result.expertId()).isEqualTo(1L);
        assertThat(result.expertName()).isEqualTo("W. M. Richards");
        verify(expertStatus).markAssigned(1L);
        verify(customerNotification).notifyExpertAssigned(new ExpertAssignedNotification(
                7L, "Ada", "ada@example.com", "W. M. Richards", "Screen flickers"));
        verify(ticketRouting).routeToExpert(new RoutedTicket(
                7L, 1L, "W. M. Richards", "wmrichards1@gmail.com", "Ada", "Dallas", "TX", "Screen flickers"));
    }

    @Test
    void reportsNoExpertAvailableWithoutSideEffects() {
        when(expertStatus.findAvailableExpert("Dallas", "TX")).thenReturn(Optional.empty());

        TicketAssignmentResult result = assignment.assign(request);

        assertThat(result.assigned()).isFalse();
        assertThat(result.expertId()).isNull();
        assertThat(result.message()).contains("No available expert");
        verify(repository, never()).markAssigned(anyLong(), anyLong());
        verify(expertStatus, never()).markAssigned(anyLong());
        verify(customerNotification, never()).notifyExpertAssigned(any());
        verify(ticketRouting, never()).routeToExpert(any());
    }

    @Test
    void failsWhenTicketIsNoLongerQueued() {
        when(expertStatus.findAvailableExpert("Dallas", "TX")).thenReturn(Optional.of(richards));
        when(repository.markAssigned(7L, 1L)).thenReturn(0);

        assertThatThrownBy(() -> assignment.assign(request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not queued");
        verify(expertStatus, never()).markAssigned(anyLong());
    }
}
