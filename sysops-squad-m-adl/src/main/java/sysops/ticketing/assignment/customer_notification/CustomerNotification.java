package sysops.ticketing.assignment.customer_notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/** Emails the customer that an expert has been assigned to their ticket. */
@Service
public class CustomerNotification {

    private static final Logger log = LoggerFactory.getLogger(CustomerNotification.class);

    private final JavaMailSender mailSender;
    private final String fromAddress;

    public CustomerNotification(JavaMailSender mailSender, @Value("${sysops.mail.from}") String fromAddress) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
    }

    public void notifyExpertAssigned(ExpertAssignedNotification notification) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(notification.customerEmail());
        message.setSubject("Sysops Squad ticket #" + notification.ticketId() + ": an expert has been assigned");
        message.setText("""
                Hello %s,

                Good news: field expert %s has been assigned to your trouble ticket #%d.

                Your problem description:
                %s

                The expert will contact you shortly.

                Penultimate Electronics Support
                """.formatted(
                notification.customerName(),
                notification.expertName(),
                notification.ticketId(),
                notification.description()));
        mailSender.send(message);
        log.info("Notified customer {} that expert {} was assigned to ticket {}",
                notification.customerEmail(), notification.expertName(), notification.ticketId());
    }
}
