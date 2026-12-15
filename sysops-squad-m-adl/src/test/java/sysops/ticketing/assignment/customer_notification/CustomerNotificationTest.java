package sysops.ticketing.assignment.customer_notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class CustomerNotificationTest {

    private final JavaMailSender mailSender = mock(JavaMailSender.class);
    private final CustomerNotification notification = new CustomerNotification(mailSender, "support@example.com");

    @Test
    void emailsTheCustomerThatAnExpertWasAssigned() {
        notification.notifyExpertAssigned(new ExpertAssignedNotification(
                7L, "Ada", "ada@example.com", "W. M. Richards", "Screen flickers"));

        ArgumentCaptor<SimpleMailMessage> sent = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(sent.capture());
        SimpleMailMessage message = sent.getValue();
        assertThat(message.getFrom()).isEqualTo("support@example.com");
        assertThat(message.getTo()).containsExactly("ada@example.com");
        assertThat(message.getSubject()).contains("#7").contains("assigned");
        assertThat(message.getText()).contains("Ada").contains("W. M. Richards").contains("Screen flickers");
    }
}
