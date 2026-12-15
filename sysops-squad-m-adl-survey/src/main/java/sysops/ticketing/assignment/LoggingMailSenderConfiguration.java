package sysops.ticketing.assignment;

import jakarta.mail.internet.MimeMessage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

/**
 * Email stub for the Assignment subdomain (the same {@link JavaMailSender} bean is what the Survey
 * domain sends its invitations through). When {@code sysops.mail.mode=log} (the default outside
 * Kubernetes) outgoing mail is written to the application log instead of an SMTP server. With
 * {@code sysops.mail.mode=smtp} Spring Boot's own auto-configuration provides the real sender from
 * the {@code spring.mail.*} properties.
 */
@Configuration
@ConditionalOnProperty(name = "sysops.mail.mode", havingValue = "log", matchIfMissing = true)
public class LoggingMailSenderConfiguration {

    private static final Logger log = LoggerFactory.getLogger("sysops.mail");

    @Bean
    public JavaMailSender loggingMailSender() {
        return new LoggingMailSender();
    }

    static final class LoggingMailSender extends JavaMailSenderImpl {

        @Override
        protected void doSend(MimeMessage[] mimeMessages, Object[] originalMessages) {
            for (MimeMessage mimeMessage : mimeMessages) {
                try {
                    log.info("[email stub] to={} subject=\"{}\"\n{}",
                            String.join(", ", java.util.Arrays.stream(mimeMessage.getAllRecipients())
                                    .map(Object::toString).toList()),
                            mimeMessage.getSubject(),
                            mimeMessage.getContent());
                } catch (Exception e) {
                    log.warn("[email stub] could not render message", e);
                }
            }
        }
    }
}
