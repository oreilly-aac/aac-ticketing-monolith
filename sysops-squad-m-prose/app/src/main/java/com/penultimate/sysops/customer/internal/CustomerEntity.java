package com.penultimate.sysops.customer.internal;

import com.penultimate.sysops.customer.Customer;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "customers")
class CustomerEntity {

    @Id
    @Column(length = 8, nullable = false)
    private String id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(nullable = false, length = 50)
    private String state;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CustomerEntity() {
    }

    CustomerEntity(String id, String name, String city, String state, String email, Instant now) {
        this.id = id;
        this.name = name;
        this.city = city;
        this.state = state;
        this.email = email;
        this.createdAt = now;
        this.updatedAt = now;
    }

    void update(String name, String city, String state, String email, Instant now) {
        this.name = name;
        this.city = city;
        this.state = state;
        this.email = email;
        this.updatedAt = now;
    }

    Customer toRecord() {
        return new Customer(id, name, city, state, email, createdAt, updatedAt);
    }

    String getId() {
        return id;
    }
}
