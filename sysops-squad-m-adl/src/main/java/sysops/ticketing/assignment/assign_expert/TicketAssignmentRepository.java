package sysops.ticketing.assignment.assign_expert;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Persistence for the Ticket Assignment component: records the assignment on the ticket. */
@Repository
public class TicketAssignmentRepository {

    private final JdbcClient jdbc;

    public TicketAssignmentRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Returns the number of rows updated (0 when the ticket is missing or no longer queued). */
    public int markAssigned(long ticketId, long expertId) {
        return jdbc.sql("""
                UPDATE tickets
                SET status = 'ASSIGNED', expert_id = :expertId, assigned_at = CURRENT_TIMESTAMP
                WHERE id = :ticketId AND status = 'QUEUED'
                """)
                .param("ticketId", ticketId)
                .param("expertId", expertId)
                .update();
    }
}
