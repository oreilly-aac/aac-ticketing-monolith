package sysops.customer.profile;

import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Persistence for the Customer Profile component (customers table). */
@Repository
public class CustomerProfileRepository {

    private final JdbcClient jdbc;

    public CustomerProfileRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<CustomerProfile> findById(String id) {
        return jdbc.sql("SELECT id, name, city, state, email FROM customers WHERE id = :id")
                .param("id", id)
                .query(CustomerProfile.class)
                .optional();
    }

    /** Returns the number of rows updated (0 when the customer does not exist). */
    public int update(CustomerProfile profile) {
        return jdbc.sql("""
                UPDATE customers
                SET name = :name, city = :city, state = :state, email = :email, updated_at = CURRENT_TIMESTAMP
                WHERE id = :id
                """)
                .param("id", profile.id())
                .param("name", profile.name())
                .param("city", profile.city())
                .param("state", profile.state())
                .param("email", profile.email())
                .update();
    }
}
