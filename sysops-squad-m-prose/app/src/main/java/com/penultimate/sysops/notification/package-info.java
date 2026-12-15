/**
 * Notification module: email delivery to customers and experts. Sends through
 * SMTP when {@code spring.mail.host} is configured, otherwise through a logging
 * stub. Every message is also recorded so it can be inspected via the API.
 * Public API is {@link com.penultimate.sysops.notification.NotificationService}.
 */
package com.penultimate.sysops.notification;
