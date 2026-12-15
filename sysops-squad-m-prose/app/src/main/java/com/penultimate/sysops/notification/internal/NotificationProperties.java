package com.penultimate.sysops.notification.internal;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings under {@code sysops.mail}. When {@code host} is blank the notification
 * module runs in stub mode and writes emails to the log instead of sending them.
 */
@ConfigurationProperties(prefix = "sysops.mail")
record NotificationProperties(
        String host,
        int port,
        String username,
        String password,
        boolean starttls,
        String from) {

    NotificationProperties {
        host = host == null ? "" : host.trim();
        if (port <= 0) {
            port = 25;
        }
        if (from == null || from.isBlank()) {
            from = "sysops-squad@penultimate-electronics.example";
        }
    }

    boolean smtpEnabled() {
        return !host.isEmpty();
    }
}
