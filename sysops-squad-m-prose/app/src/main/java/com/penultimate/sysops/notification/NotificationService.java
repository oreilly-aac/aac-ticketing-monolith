package com.penultimate.sysops.notification;

import java.util.List;

/** Public API of the notification module. */
public interface NotificationService {

    /**
     * Sends the email and records the outcome. Delivery failures are recorded,
     * not thrown: a broken mail server must not block ticket assignment.
     */
    Notification send(EmailMessage message);

    /** All recorded notifications, newest first. */
    List<Notification> list();
}
