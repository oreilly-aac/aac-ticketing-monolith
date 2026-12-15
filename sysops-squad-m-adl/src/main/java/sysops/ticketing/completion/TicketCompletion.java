package sysops.ticketing.completion;

import java.time.Clock;
import java.time.OffsetDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import sysops.ticketing.assignment.expert_status.ExpertStatus;
import sysops.ticketing.completion.TicketCompletionRepository.TicketState;

/** Marks a ticket complete and releases its expert back to the available pool. */
@Service
public class TicketCompletion {

    private static final Logger log = LoggerFactory.getLogger(TicketCompletion.class);

    private final TicketCompletionRepository repository;
    private final ExpertStatus expertStatus;
    private final Clock clock;

    @Autowired
    public TicketCompletion(TicketCompletionRepository repository, ExpertStatus expertStatus) {
        this(repository, expertStatus, Clock.systemUTC());
    }

    TicketCompletion(TicketCompletionRepository repository, ExpertStatus expertStatus, Clock clock) {
        this.repository = repository;
        this.expertStatus = expertStatus;
        this.clock = clock;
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
        return new CompletedTicket(ticketId, state.expertId(), "COMPLETED", completedAt);
    }
}
