package com.penultimate.sysops.notification.internal;

import com.penultimate.sysops.notification.Notification;
import com.penultimate.sysops.notification.NotificationService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Read-only view of sent emails, handy when no mail sink is available. */
@RestController
@RequestMapping("/api/notifications")
class NotificationController {

    private final NotificationService notifications;

    NotificationController(NotificationService notifications) {
        this.notifications = notifications;
    }

    @GetMapping
    List<Notification> list() {
        return notifications.list();
    }
}
