package sysops.ticketing.assignment.customer_notification;

/**
 * Everything Customer Notification needs to tell a customer that an expert is on the way. The
 * customer's name and email arrive here on the queue message; this component never reads the
 * Customer domain's data.
 */
public record ExpertAssignedNotification(
        long ticketId,
        String customerName,
        String customerEmail,
        String expertName,
        String description) {
}
