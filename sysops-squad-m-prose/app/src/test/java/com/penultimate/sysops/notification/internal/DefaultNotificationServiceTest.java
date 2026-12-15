package com.penultimate.sysops.notification.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

import com.penultimate.sysops.notification.EmailMessage;
import com.penultimate.sysops.notification.NotificationKind;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class DefaultNotificationServiceTest {

    private static final Instant NOW = Instant.parse("2026-09-11T12:00:00Z");
    private static final EmailMessage MESSAGE = new EmailMessage(
            NotificationKind.CUSTOMER_ASSIGNED, 7L, "ada@example.com", "Expert assigned", "Hello Ada");

    @Mock
    private MailTransport transport;

    @Mock
    private NotificationRepository repository;

    private DefaultNotificationService service;

    @BeforeEach
    void setUp() {
        service = new DefaultNotificationService(transport, repository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void recordsSuccessfulDelivery() {
        stubSmtpAndSave();

        var notification = service.send(MESSAGE);

        assertThat(notification.id()).isEqualTo(42L);
        assertThat(notification.delivered()).isTrue();
        assertThat(notification.channel()).isEqualTo("SMTP");
        assertThat(notification.recipient()).isEqualTo("ada@example.com");
        assertThat(notification.ticketId()).isEqualTo(7L);
        assertThat(notification.createdAt()).isEqualTo(NOW);
    }

    @Test
    void recordsFailureInsteadOfThrowing() {
        stubSmtpAndSave();
        doThrow(new MailSendException("connection refused")).when(transport).deliver(MESSAGE);

        var notification = service.send(MESSAGE);

        assertThat(notification.delivered()).isFalse();
        assertThat(notification.detail()).contains("connection refused");
    }

    @Test
    void loggingStubAlwaysDelivers() {
        var stub = new LoggingMailTransport();

        stub.deliver(MESSAGE);

        assertThat(stub.channel()).isEqualTo("LOG");
    }

    /** The repository assigns the identity column on save; emulate that here. */
    private void stubSmtpAndSave() {
        when(transport.channel()).thenReturn("SMTP");
        when(repository.save(any())).thenAnswer(invocation -> {
            NotificationEntity entity = invocation.getArgument(0);
            ReflectionTestUtils.setField(entity, "id", 42L);
            return entity;
        });
    }
}
