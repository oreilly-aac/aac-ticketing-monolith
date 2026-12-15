package sysops.ticketing.assignment.routing;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * "Uploads" an assigned ticket to the expert's mobile device. The upload is stubbed by emailing
 * the expert (the seeded Expert ID 1 receives mail at wmrichards1@gmail.com).
 */
@Service
public class TicketRouting {

    private static final Logger log = LoggerFactory.getLogger(TicketRouting.class);

    private final JavaMailSender mailSender;
    private final String fromAddress;

    public TicketRouting(JavaMailSender mailSender, @Value("${sysops.mail.from}") String fromAddress) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
    }

    public void routeToExpert(RoutedTicket ticket) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(ticket.expertEmail());
        message.setSubject("New ticket #" + ticket.ticketId() + " routed to you (" + ticket.city() + ", " + ticket.state() + ")");
        message.setText("""
                %s,

                Ticket #%d has been assigned to you and uploaded to your mobile device.

                Customer: %s
                Location: %s, %s
                Problem:
                %s

                Sysops Squad dispatch
                """.formatted(
                ticket.expertName(),
                ticket.ticketId(),
                ticket.customerName(),
                ticket.city(),
                ticket.state(),
                ticket.description()));
        mailSender.send(message);
        log.info("Routed ticket {} to expert {} ({})", ticket.ticketId(), ticket.expertId(), ticket.expertEmail());
    }
}
