package sysops.ticketing.assignment.expert_status;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Persistence for the Expert Status component (experts table). */
@Repository
public class ExpertStatusRepository {

    private static final String SELECT = "SELECT id, name, email, city, state, status FROM experts";

    private final JdbcClient jdbc;

    public ExpertStatusRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Expert> findAll() {
        return jdbc.sql(SELECT + " ORDER BY id").query(Expert.class).list();
    }

    public Optional<Expert> findById(long id) {
        return jdbc.sql(SELECT + " WHERE id = :id").param("id", id).query(Expert.class).optional();
    }

    /** Available experts in the given city and state, lowest ID first. */
    public List<Expert> findAvailableInCity(String city, String state) {
        return jdbc.sql(SELECT + """
                 WHERE status = 'AVAILABLE'
                   AND LOWER(city) = LOWER(:city)
                   AND LOWER(state) = LOWER(:state)
                 ORDER BY id
                """)
                .param("city", city)
                .param("state", state)
                .query(Expert.class)
                .list();
    }

    /** Available experts anywhere in the given state, lowest ID first. */
    public List<Expert> findAvailableInState(String state) {
        return jdbc.sql(SELECT + " WHERE status = 'AVAILABLE' AND LOWER(state) = LOWER(:state) ORDER BY id")
                .param("state", state)
                .query(Expert.class)
                .list();
    }

    /** Returns the number of rows updated (0 when the expert does not exist). */
    public int updateStatus(long id, ExpertAvailability status) {
        return jdbc.sql("UPDATE experts SET status = :status WHERE id = :id")
                .param("status", status.name())
                .param("id", id)
                .update();
    }
}
