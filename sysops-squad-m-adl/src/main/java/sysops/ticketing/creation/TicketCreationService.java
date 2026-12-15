package sysops.ticketing.creation;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import sysops.ticketing.ticket_queue.QueuedTicket;
import sysops.ticketing.ticket_queue.TicketQueue;

/** Creates trouble tickets and places them on the work queue tagged with the customer's location. */
@Service
public class TicketCreationService {

    private static final Logger log = LoggerFactory.getLogger(TicketCreationService.class);

    private final TicketCreationRepository repository;
    private final TicketQueue ticketQueue;
    private final Clock clock;

    @Autowired
    public TicketCreationService(TicketCreationRepository repository, TicketQueue ticketQueue) {
        this(repository, ticketQueue, Clock.systemUTC());
    }

    TicketCreationService(TicketCreationRepository repository, TicketQueue ticketQueue, Clock clock) {
        this.repository = repository;
        this.ticketQueue = ticketQueue;
        this.clock = clock;
    }

    /** Returns the new ticket, or empty when the customer is unknown. */
    @Transactional
    public Optional<Ticket> createTicket(CreateTicketRequest request) {
        Optional<TicketCustomer> customer = repository.findCustomer(request.customerId().trim());
        if (customer.isEmpty()) {
            return Optional.empty();
        }
        TicketCustomer c = customer.get();
        OffsetDateTime now = OffsetDateTime.now(clock);
        String description = request.description().trim();
        long ticketId = repository.insertQueuedTicket(c.id(), description, c.city(), c.state(), now);

        ticketQueue.enqueue(new QueuedTicket(ticketId, c.id(), c.name(), c.email(), c.city(), c.state(), description, now));
        log.info("Created ticket {} for customer {} in {}, {}", ticketId, c.id(), c.city(), c.state());

        return repository.findById(ticketId);
    }

    @Transactional(readOnly = true)
    public List<Ticket> listTickets() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<Ticket> findTicket(long ticketId) {
        return repository.findById(ticketId);
    }
}
