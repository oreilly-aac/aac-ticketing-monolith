package sysops.ticketing.completion;

import java.time.Clock;
import java.time.OffsetDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import sysops.ticketing.assignment.expert_status.ExpertStatus;
import sysops.ticketing.completion.TicketCompletionRepository.TicketState;

/**
 * Marks a ticket complete and releases its expert back to the available pool.
 *
 * <p>The {@link CompletedTicket} is also published as a Spring application event so that
 * downstream concerns (such as the customer satisfaction survey) can react to a completion without
 * this component depending on them.
 */
@Service
public class TicketCompletion {

    private static final Logger log = LoggerFactory.getLogger(TicketCompletion.class);

    private final TicketCompletionRepository repository;
    private final ExpertStatus expertStatus;
    private final Clock clock;
    private final ApplicationEventPublisher events;

    @Autowired
    public TicketCompletion(TicketCompletionRepository repository, ExpertStatus expertStatus,
                            ApplicationEventPublisher events) {
        this(repository, expertStatus, Clock.systemUTC(), events);
    }

    TicketCompletion(TicketCompletionRepository repository, ExpertStatus expertStatus, Clock clock) {
        this(repository, expertStatus, clock, event -> { });
    }

    TicketCompletion(TicketCompletionRepository repository, ExpertStatus expertStatus, Clock clock,
                     ApplicationEventPublisher events) {
        this.repository = repository;
        this.expertStatus = expertStatus;
        this.clock = clock;
        this.events = events;
    }

    @Transactional
    public CompletedTicket complete(long ticketId) {
        TicketState state = repository.findState(ticketId)
                .orElseThrow(() -> new TicketCompletionException("Ticket " + ticketId + " not found", true));
        if (!"ASSIGNED".equals(state.status())) {
            throw new TicketCompletionException(
                    "Ticket " + ticketId + " is " + state.status() + "; only ASSIGNED tickets can be completed", false);
        }
        OffsetDateTime completedAt = OffsetDateTime.now(clock);
        if (repository.markCompleted(ticketId, completedAt) == 0) {
            throw new TicketCompletionException("Ticket " + ticketId + " could not be completed", false);
        }
        if (state.expertId() != null) {
            expertStatus.markAvailable(state.expertId());
        }
        log.info("Completed ticket {}; expert {} is available again", ticketId, state.expertId());
        CompletedTicket completed = new CompletedTicket(ticketId, state.expertId(), "COMPLETED", completedAt);
        events.publishEvent(completed);
        return completed;
    }
}
