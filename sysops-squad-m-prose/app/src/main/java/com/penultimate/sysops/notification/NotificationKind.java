package com.penultimate.sysops.notification;

/** Why a message was sent. */
public enum NotificationKind {
    /** Tells the customer which expert has been assigned to their ticket. */
    CUSTOMER_ASSIGNED,
    /** "Uploads" the ticket to the expert's mobile device (stubbed as email). */
    TICKET_ROUTED
}
