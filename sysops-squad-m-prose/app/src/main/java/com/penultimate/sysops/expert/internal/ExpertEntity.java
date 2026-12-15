package com.penultimate.sysops.expert.internal;

import com.penultimate.sysops.expert.Expert;
import com.penultimate.sysops.expert.ExpertStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "experts")
class ExpertEntity {

    @Id
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(nullable = false, length = 50)
    private String state;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ExpertStatus status;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ExpertEntity() {
    }

    void setStatus(ExpertStatus status, Instant now) {
        this.status = status;
        this.updatedAt = now;
    }

    Expert toRecord() {
        return new Expert(id, name, email, city, state, status, updatedAt);
    }
}
