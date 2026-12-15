package com.penultimate.sysops.notification;

import java.time.Instant;

/** Record of a sent (or attempted) email. {@code channel} is SMTP or LOG. */
public record Notification(
        long id,
        NotificationKind kind,
        Long ticketId,
        String recipient,
        String subject,
        String body,
        String channel,
        boolean delivered,
        String detail,
        Instant createdAt) {
}
