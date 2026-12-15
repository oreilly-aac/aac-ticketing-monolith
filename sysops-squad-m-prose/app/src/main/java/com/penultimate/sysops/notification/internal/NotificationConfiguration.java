package com.penultimate.sysops.notification.internal;

import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSenderImpl;

@Configuration
@EnableConfigurationProperties(NotificationProperties.class)
class NotificationConfiguration {

    private static final Logger log = LoggerFactory.getLogger(NotificationConfiguration.class);
    private static final int TIMEOUT_MILLIS = 5000;

    /** SMTP when {@code sysops.mail.host} is set (env MAIL_HOST), otherwise the logging stub. */
    @Bean
    MailTransport mailTransport(NotificationProperties properties) {
        if (!properties.smtpEnabled()) {
            log.info("No MAIL_HOST configured: emails will be written to the log (stub mode)");
            return new LoggingMailTransport();
        }
        var sender = new JavaMailSenderImpl();
        sender.setHost(properties.host());
        sender.setPort(properties.port());
        boolean auth = properties.username() != null && !properties.username().isBlank();
        if (auth) {
            sender.setUsername(properties.username());
            sender.setPassword(properties.password());
        }
        var javaMail = new Properties();
        javaMail.put("mail.smtp.auth", String.valueOf(auth));
        javaMail.put("mail.smtp.starttls.enable", String.valueOf(properties.starttls()));
        javaMail.put("mail.smtp.connectiontimeout", String.valueOf(TIMEOUT_MILLIS));
        javaMail.put("mail.smtp.timeout", String.valueOf(TIMEOUT_MILLIS));
        javaMail.put("mail.smtp.writetimeout", String.valueOf(TIMEOUT_MILLIS));
        sender.setJavaMailProperties(javaMail);
        log.info("SMTP delivery enabled via {}:{} sending as {}", properties.host(), properties.port(), properties.from());
        return new SmtpMailTransport(sender, properties.from());
    }
}
