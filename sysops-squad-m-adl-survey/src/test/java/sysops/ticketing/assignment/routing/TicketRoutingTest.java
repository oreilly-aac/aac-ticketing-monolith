package sysops.ticketing.assignment.routing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class TicketRoutingTest {

    private final JavaMailSender mailSender = mock(JavaMailSender.class);
    private final TicketRouting routing = new TicketRouting(mailSender, "dispatch@example.com");

    @Test
    void uploadsTheTicketToTheExpertByEmail() {
        routing.routeToExpert(new RoutedTicket(
                7L, 1L, "W. M. Richards", "wmrichards1@gmail.com", "Ada", "Dallas", "TX", "Screen flickers"));

        ArgumentCaptor<SimpleMailMessage> sent = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(sent.capture());
        SimpleMailMessage message = sent.getValue();
        assertThat(message.getFrom()).isEqualTo("dispatch@example.com");
        assertThat(message.getTo()).containsExactly("wmrichards1@gmail.com");
        assertThat(message.getSubject()).contains("#7").contains("Dallas, TX");
        assertThat(message.getText()).contains("mobile device").contains("Ada").contains("Screen flickers");
    }
}
