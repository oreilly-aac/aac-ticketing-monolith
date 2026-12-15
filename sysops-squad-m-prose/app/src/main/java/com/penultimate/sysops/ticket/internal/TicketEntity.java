package com.penultimate.sysops.ticket.internal;

import com.penultimate.sysops.ticket.Ticket;
import com.penultimate.sysops.ticket.TicketStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "tickets")
class TicketEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_id", nullable = false, length = 8)
    private String customerId;

    @Column(name = "customer_name", nullable = false, length = 200)
    private String customerName;

    @Column(nullable = false, length = 4000)
    private String description;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(nullable = false, length = 50)
    private String state;

    /** Location tag on the work queue, for example "Atlanta, GA". */
    @Column(name = "location_tag", nullable = false, length = 160)
    private String locationTag;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TicketStatus status;

    @Column(name = "expert_id")
    private Long expertId;

    @Column(name = "expert_name", length = 200)
    private String expertName;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "assigned_at")
    private Instant assignedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected TicketEntity() {
    }

    TicketEntity(String customerId, String customerName, String description, String city, String state,
            String locationTag, Instant now) {
        this.customerId = customerId;
        this.customerName = customerName;
        this.description = description;
        this.city = city;
        this.state = state;
        this.locationTag = locationTag;
        this.status = TicketStatus.QUEUED;
        this.createdAt = now;
    }

    void assign(long expertId, String expertName, Instant now) {
        this.expertId = expertId;
        this.expertName = expertName;
        this.status = TicketStatus.ASSIGNED;
        this.assignedAt = now;
    }

    void complete(Instant now) {
        this.status = TicketStatus.COMPLETED;
        this.completedAt = now;
    }

    Ticket toRecord() {
        return new Ticket(id, customerId, customerName, description, locationTag, status, expertId, expertName,
                createdAt, assignedAt, completedAt);
    }

    Long getId() {
        return id;
    }

    String getCustomerId() {
        return customerId;
    }

    String getDescription() {
        return description;
    }

    String getCity() {
        return city;
    }

    String getState() {
        return state;
    }

    String getLocationTag() {
        return locationTag;
    }

    TicketStatus getStatus() {
        return status;
    }

    Long getExpertId() {
        return expertId;
    }
}
