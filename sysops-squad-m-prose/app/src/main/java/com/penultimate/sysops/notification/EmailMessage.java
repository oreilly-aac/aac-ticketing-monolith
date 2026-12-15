package com.penultimate.sysops.notification;

/** An outbound email. {@code ticketId} links the message to the ticket that caused it. */
public record EmailMessage(
        NotificationKind kind,
        Long ticketId,
        String recipient,
        String subject,
        String body) {
}
