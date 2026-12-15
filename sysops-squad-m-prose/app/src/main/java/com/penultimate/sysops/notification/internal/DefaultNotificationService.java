package com.penultimate.sysops.notification.internal;

import com.penultimate.sysops.notification.EmailMessage;
import com.penultimate.sysops.notification.Notification;
import com.penultimate.sysops.notification.NotificationService;
import java.time.Clock;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class DefaultNotificationService implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(DefaultNotificationService.class);
    private static final int MAX_DETAIL = 500;

    private final MailTransport transport;
    private final NotificationRepository notifications;
    private final Clock clock;

    DefaultNotificationService(MailTransport transport, NotificationRepository notifications, Clock clock) {
        this.transport = transport;
        this.notifications = notifications;
        this.clock = clock;
    }

    @Override
    public Notification send(EmailMessage message) {
        boolean delivered;
        String detail;
        try {
            transport.deliver(message);
            delivered = true;
            detail = "Delivered via " + transport.channel();
        } catch (RuntimeException e) {
            delivered = false;
            detail = abbreviate("Delivery failed: " + e.getMessage());
            log.warn("Email to {} ({}) failed via {}: {}", message.recipient(), message.kind(), transport.channel(),
                    e.getMessage());
        }
        var entity = new NotificationEntity(message.kind(), message.ticketId(), message.recipient(),
                message.subject(), message.body(), transport.channel(), delivered, detail, clock.instant());
        return notifications.save(entity).toRecord();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Notification> list() {
        return notifications.findAllByOrderByIdDesc().stream().map(NotificationEntity::toRecord).toList();
    }

    private static String abbreviate(String text) {
        return text.length() <= MAX_DETAIL ? text : text.substring(0, MAX_DETAIL);
    }
}
