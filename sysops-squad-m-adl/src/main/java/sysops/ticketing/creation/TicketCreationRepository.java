package sysops.ticketing.creation;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

/** Persistence for the Ticket Creation component (tickets table). */
@Repository
public class TicketCreationRepository {

    private static final String SELECT_TICKETS = """
            SELECT t.id, t.customer_id, c.name AS customer_name, t.description, t.city, t.state, t.status,
                   t.expert_id, e.name AS expert_name, t.created_at, t.assigned_at, t.completed_at
            FROM tickets t
            JOIN customers c ON c.id = t.customer_id
            LEFT JOIN experts e ON e.id = t.expert_id
            """;

    private final JdbcClient jdbc;

    public TicketCreationRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Read-only lookup of the customer facts that go on the queue message. Ticket Creation is the
     * only ticketing component that touches customer data, and only to tag the queue message.
     */
    public Optional<TicketCustomer> findCustomer(String customerId) {
        return jdbc.sql("SELECT id, name, email, city, state FROM customers WHERE id = :id")
                .param("id", customerId)
                .query(TicketCustomer.class)
                .optional();
    }

    public long insertQueuedTicket(String customerId, String description, String city, String state,
                                   OffsetDateTime createdAt) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.sql("""
                INSERT INTO tickets (customer_id, description, city, state, status, created_at)
                VALUES (:customerId, :description, :city, :state, 'QUEUED', :createdAt)
                """)
                .param("customerId", customerId)
                .param("description", description)
                .param("city", city)
                .param("state", state)
                .param("createdAt", createdAt)
                .update(keys, "id");
        Number key = keys.getKey();
        if (key == null) {
            throw new IllegalStateException("Database did not return a ticket id");
        }
        return key.longValue();
    }

    public Optional<Ticket> findById(long id) {
        return jdbc.sql(SELECT_TICKETS + " WHERE t.id = :id")
                .param("id", id)
                .query(Ticket.class)
                .optional();
    }

    /** Newest first. */
    public List<Ticket> findAll() {
        return jdbc.sql(SELECT_TICKETS + " ORDER BY t.created_at DESC, t.id DESC").query(Ticket.class).list();
    }
}
