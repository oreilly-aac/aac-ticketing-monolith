package sysops.ticketing.assignment.assign_expert;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import sysops.ticketing.assignment.customer_notification.CustomerNotification;
import sysops.ticketing.assignment.customer_notification.ExpertAssignedNotification;
import sysops.ticketing.assignment.expert_status.Expert;
import sysops.ticketing.assignment.expert_status.ExpertStatus;
import sysops.ticketing.assignment.routing.RoutedTicket;
import sysops.ticketing.assignment.routing.TicketRouting;

/**
 * Matches an available expert to a queued ticket by the location carried on the queue message,
 * then notifies the customer, routes the ticket to the expert and marks the expert as assigned.
 */
@Service
public class TicketAssignment {

    private static final Logger log = LoggerFactory.getLogger(TicketAssignment.class);

    private final TicketAssignmentRepository repository;
    private final ExpertStatus expertStatus;
    private final CustomerNotification customerNotification;
    private final TicketRouting ticketRouting;

    public TicketAssignment(TicketAssignmentRepository repository,
                            ExpertStatus expertStatus,
                            CustomerNotification customerNotification,
                            TicketRouting ticketRouting) {
        this.repository = repository;
        this.expertStatus = expertStatus;
        this.customerNotification = customerNotification;
        this.ticketRouting = ticketRouting;
    }

    @Transactional
    public TicketAssignmentResult assign(TicketAssignmentRequest request) {
        Optional<Expert> match = expertStatus.findAvailableExpert(request.city(), request.state());
        if (match.isEmpty()) {
            log.info("No available expert for ticket {} in {}, {}", request.ticketId(), request.city(), request.state());
            return TicketAssignmentResult.noExpertAvailable(request.ticketId(), request.city(), request.state());
        }
        Expert expert = match.get();
        if (repository.markAssigned(request.ticketId(), expert.id()) == 0) {
            throw new IllegalStateException("Ticket " + request.ticketId() + " is not queued for assignment");
        }
        expertStatus.markAssigned(expert.id());

        customerNotification.notifyExpertAssigned(new ExpertAssignedNotification(
                request.ticketId(),
                request.customerName(),
                request.customerEmail(),
                expert.name(),
                request.description()));

        ticketRouting.routeToExpert(new RoutedTicket(
                request.ticketId(),
                expert.id(),
                expert.name(),
                expert.email(),
                request.customerName(),
                request.city(),
                request.state(),
                request.description()));

        log.info("Assigned ticket {} to expert {} ({})", request.ticketId(), expert.id(), expert.name());
        return TicketAssignmentResult.assigned(request.ticketId(), expert.id(), expert.name());
    }
}
