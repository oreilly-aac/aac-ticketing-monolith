package com.penultimate.sysops.ticket.internal;

import com.penultimate.sysops.customer.Customer;
import com.penultimate.sysops.customer.CustomerService;
import com.penultimate.sysops.expert.Expert;
import com.penultimate.sysops.expert.ExpertService;
import com.penultimate.sysops.expert.ExpertStatus;
import com.penultimate.sysops.notification.EmailMessage;
import com.penultimate.sysops.notification.NotificationKind;
import com.penultimate.sysops.notification.NotificationService;
import com.penultimate.sysops.shared.ConflictException;
import com.penultimate.sysops.shared.NotFoundException;
import com.penultimate.sysops.ticket.CreateTicketRequest;
import com.penultimate.sysops.ticket.Ticket;
import com.penultimate.sysops.ticket.TicketService;
import com.penultimate.sysops.ticket.TicketStatus;
import java.time.Clock;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class DefaultTicketService implements TicketService {

    private final TicketRepository tickets;
    private final WorkQueue workQueue;
    private final CustomerService customers;
    private final ExpertService experts;
    private final NotificationService notifications;
    private final Clock clock;

    DefaultTicketService(TicketRepository tickets, WorkQueue workQueue, CustomerService customers,
            ExpertService experts, NotificationService notifications, Clock clock) {
        this.tickets = tickets;
        this.workQueue = workQueue;
        this.customers = customers;
        this.experts = experts;
        this.notifications = notifications;
        this.clock = clock;
    }

    @Override
    public Ticket create(CreateTicketRequest request) {
        Customer customer = customers.get(request.customerId().trim());
        var ticket = new TicketEntity(
                customer.id(),
                customer.name(),
                request.description().trim(),
                customer.city(),
                customer.state(),
                customer.location(),
                clock.instant());
        return workQueue.enqueue(ticket).toRecord();
    }

    @Override
    @Transactional(readOnly = true)
    public Ticket get(long id) {
        return find(id).toRecord();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Ticket> list() {
        return tickets.findAllByOrderByCreatedAtDescIdDesc().stream().map(TicketEntity::toRecord).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Ticket> queue() {
        return workQueue.pending().stream().map(TicketEntity::toRecord).toList();
    }

    @Override
    public Ticket assign(long id) {
        var ticket = find(id);
        if (ticket.getStatus() != TicketStatus.QUEUED) {
            throw new ConflictException("Ticket " + id + " is " + ticket.getStatus() + ", only queued tickets can be assigned");
        }
        Expert expert = experts.findAvailableNear(ticket.getCity(), ticket.getState())
                .orElseThrow(() -> new ConflictException(
                        "No available expert near " + ticket.getLocationTag() + " for ticket " + id));

        // Assignment: bind the expert and take them out of the available pool.
        experts.updateStatus(expert.id(), ExpertStatus.ASSIGNED);
        ticket.assign(expert.id(), expert.name(), clock.instant());
        var saved = tickets.save(ticket);

        // Notification: tell the customer who is coming.
        Customer customer = customers.get(ticket.getCustomerId());
        notifications.send(customerAssignedEmail(saved, customer, expert));

        // Routing: "upload" the ticket to the expert's mobile device (stubbed as email).
        notifications.send(ticketRoutedEmail(saved, customer, expert));

        return saved.toRecord();
    }

    @Override
    public Ticket complete(long id) {
        var ticket = find(id);
        if (ticket.getStatus() != TicketStatus.ASSIGNED) {
            throw new ConflictException("Ticket " + id + " is " + ticket.getStatus() + ", only assigned tickets can be completed");
        }
        ticket.complete(clock.instant());
        var saved = tickets.save(ticket);
        if (ticket.getExpertId() != null) {
            experts.updateStatus(ticket.getExpertId(), ExpertStatus.AVAILABLE);
        }
        return saved.toRecord();
    }

    private TicketEntity find(long id) {
        return tickets.findById(id).orElseThrow(() -> new NotFoundException("Ticket " + id + " not found"));
    }

    private static EmailMessage customerAssignedEmail(TicketEntity ticket, Customer customer, Expert expert) {
        var subject = "Sysops Squad: expert assigned to ticket #" + ticket.getId();
        var body = """
                Hello %s,

                Good news: field expert %s (based in %s) has been assigned to your trouble ticket #%d.

                Your problem description:
                %s

                The expert has received the ticket and will be in touch shortly.

                Penultimate Electronics Support
                """.formatted(customer.name(), expert.name(), expert.location(), ticket.getId(), ticket.getDescription());
        return new EmailMessage(NotificationKind.CUSTOMER_ASSIGNED, ticket.getId(), customer.email(), subject, body);
    }

    private static EmailMessage ticketRoutedEmail(TicketEntity ticket, Customer customer, Expert expert) {
        var subject = "Sysops Squad: new ticket #" + ticket.getId() + " routed to you";
        var body = """
                Ticket #%d has been uploaded to your device.

                Customer: %s (%s)
                Location: %s
                Contact:  %s

                Problem:
                %s

                Mark the ticket complete in Sysops Squad M when the work is done.
                """.formatted(ticket.getId(), customer.name(), customer.id(), ticket.getLocationTag(), customer.email(),
                ticket.getDescription());
        return new EmailMessage(NotificationKind.TICKET_ROUTED, ticket.getId(), expert.email(), subject, body);
    }
}
