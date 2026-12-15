package sysops.ticketing.ticket_queue;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Persistence for the Ticket Queue component (ticket_queue table). */
@Repository
public class TicketQueueRepository {

    private static final String SELECT = """
            SELECT ticket_id, customer_id, customer_name, customer_email, city, state, description, enqueued_at
            FROM ticket_queue
            """;

    private final JdbcClient jdbc;

    public TicketQueueRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(QueuedTicket ticket) {
        jdbc.sql("""
                INSERT INTO ticket_queue
                    (ticket_id, customer_id, customer_name, customer_email, city, state, description, enqueued_at)
                VALUES
                    (:ticketId, :customerId, :customerName, :customerEmail, :city, :state, :description, :enqueuedAt)
                """)
                .param("ticketId", ticket.ticketId())
                .param("customerId", ticket.customerId())
                .param("customerName", ticket.customerName())
                .param("customerEmail", ticket.customerEmail())
                .param("city", ticket.city())
                .param("state", ticket.state())
                .param("description", ticket.description())
                .param("enqueuedAt", ticket.enqueuedAt())
                .update();
    }

    public Optional<QueuedTicket> findByTicketId(long ticketId) {
        return jdbc.sql(SELECT + " WHERE ticket_id = :ticketId")
                .param("ticketId", ticketId)
                .query(QueuedTicket.class)
                .optional();
    }

    /** Oldest first. */
    public List<QueuedTicket> findAll() {
        return jdbc.sql(SELECT + " ORDER BY enqueued_at, ticket_id").query(QueuedTicket.class).list();
    }

    public int delete(long ticketId) {
        return jdbc.sql("DELETE FROM ticket_queue WHERE ticket_id = :ticketId")
                .param("ticketId", ticketId)
                .update();
    }
}
