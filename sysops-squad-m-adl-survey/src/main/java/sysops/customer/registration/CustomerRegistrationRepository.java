package sysops.customer.registration;

import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Persistence for the Customer Registration component (customers table). */
@Repository
public class CustomerRegistrationRepository {

    private final JdbcClient jdbc;

    public CustomerRegistrationRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public boolean exists(String id) {
        Integer count = jdbc.sql("SELECT COUNT(*) FROM customers WHERE id = :id")
                .param("id", id)
                .query(Integer.class)
                .single();
        return count > 0;
    }

    public void insert(RegisteredCustomer customer) {
        jdbc.sql("""
                INSERT INTO customers (id, name, city, state, email)
                VALUES (:id, :name, :city, :state, :email)
                """)
                .param("id", customer.id())
                .param("name", customer.name())
                .param("city", customer.city())
                .param("state", customer.state())
                .param("email", customer.email())
                .update();
    }

    public List<RegisteredCustomer> findAll() {
        return jdbc.sql("SELECT id, name, city, state, email FROM customers ORDER BY created_at, id")
                .query(RegisteredCustomer.class)
                .list();
    }
}
