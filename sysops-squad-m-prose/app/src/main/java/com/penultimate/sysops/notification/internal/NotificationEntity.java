package com.penultimate.sysops.notification.internal;

import com.penultimate.sysops.notification.Notification;
import com.penultimate.sysops.notification.NotificationKind;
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
@Table(name = "notifications")
class NotificationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private NotificationKind kind;

    @Column(name = "ticket_id")
    private Long ticketId;

    @Column(nullable = false, length = 254)
    private String recipient;

    @Column(nullable = false, length = 300)
    private String subject;

    @Column(nullable = false, length = 4000)
    private String body;

    @Column(nullable = false, length = 10)
    private String channel;

    @Column(nullable = false)
    private boolean delivered;

    @Column(length = 500)
    private String detail;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected NotificationEntity() {
    }

    NotificationEntity(NotificationKind kind, Long ticketId, String recipient, String subject, String body,
            String channel, boolean delivered, String detail, Instant createdAt) {
        this.kind = kind;
        this.ticketId = ticketId;
        this.recipient = recipient;
        this.subject = subject;
        this.body = body;
        this.channel = channel;
        this.delivered = delivered;
        this.detail = detail;
        this.createdAt = createdAt;
    }

    Notification toRecord() {
        return new Notification(id, kind, ticketId, recipient, subject, body, channel, delivered, detail, createdAt);
    }
}
