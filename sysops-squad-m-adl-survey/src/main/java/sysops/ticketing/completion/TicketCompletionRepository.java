package sysops.ticketing.completion;

import java.time.OffsetDateTime;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Persistence for the Ticket Completion component (tickets table). */
@Repository
public class TicketCompletionRepository {

    private final JdbcClient jdbc;

    public TicketCompletionRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** The ticket's current status and expert, if the ticket exists. */
    public Optional<TicketState> findState(long ticketId) {
        return jdbc.sql("SELECT id, status, expert_id FROM tickets WHERE id = :id")
                .param("id", ticketId)
                .query(TicketState.class)
                .optional();
    }

    /** Returns the number of rows updated (0 when the ticket is not currently assigned). */
    public int markCompleted(long ticketId, OffsetDateTime completedAt) {
        return jdbc.sql("""
                UPDATE tickets
                SET status = 'COMPLETED', completed_at = :completedAt
                WHERE id = :id AND status = 'ASSIGNED'
                """)
                .param("id", ticketId)
                .param("completedAt", completedAt)
                .update();
    }

    public record TicketState(long id, String status, Long expertId) {
    }
}
