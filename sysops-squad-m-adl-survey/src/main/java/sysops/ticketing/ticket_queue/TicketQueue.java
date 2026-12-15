package sysops.ticketing.ticket_queue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import sysops.ticketing.assignment.assign_expert.TicketAssignment;
import sysops.ticketing.assignment.assign_expert.TicketAssignmentRequest;
import sysops.ticketing.assignment.assign_expert.TicketAssignmentResult;

/**
 * The work queue. Ticket Creation places location-tagged messages on it; dispatching a message
 * hands it to Ticket Assignment and removes it from the queue once an expert has taken it.
 */
@Service
public class TicketQueue {

    private static final Logger log = LoggerFactory.getLogger(TicketQueue.class);

    private final TicketQueueRepository repository;
    private final TicketAssignment ticketAssignment;

    public TicketQueue(TicketQueueRepository repository, TicketAssignment ticketAssignment) {
        this.repository = repository;
        this.ticketAssignment = ticketAssignment;
    }

    @Transactional
    public void enqueue(QueuedTicket ticket) {
        repository.insert(ticket);
        log.info("Queued ticket {} for {}, {}", ticket.ticketId(), ticket.city(), ticket.state());
    }

    @Transactional(readOnly = true)
    public List<QueuedTicket> listQueue() {
        return repository.findAll();
    }

    /** Dispatches one queued ticket to assignment; empty when the ticket is not on the queue. */
    @Transactional
    public Optional<TicketAssignmentResult> dispatch(long ticketId) {
        return repository.findByTicketId(ticketId).map(this::dispatch);
    }

    /** Dispatches every queued ticket, oldest first, and reports each outcome. */
    @Transactional
    public List<TicketAssignmentResult> dispatchAll() {
        List<TicketAssignmentResult> results = new ArrayList<>();
        for (QueuedTicket queued : repository.findAll()) {
            results.add(dispatch(queued));
        }
        return results;
    }

    private TicketAssignmentResult dispatch(QueuedTicket queued) {
        TicketAssignmentResult result = ticketAssignment.assign(new TicketAssignmentRequest(
                queued.ticketId(),
                queued.customerId(),
                queued.customerName(),
                queued.customerEmail(),
                queued.city(),
                queued.state(),
                queued.description()));
        if (result.assigned()) {
            repository.delete(queued.ticketId());
            log.info("Removed ticket {} from the queue", queued.ticketId());
        }
        return result;
    }
}
