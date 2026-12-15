package com.penultimate.sysops.notification.internal;

import com.penultimate.sysops.notification.EmailMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Email stub used when no SMTP host is configured: the message is written to the application log. */
class LoggingMailTransport implements MailTransport {

    private static final Logger log = LoggerFactory.getLogger(LoggingMailTransport.class);

    @Override
    public String channel() {
        return "LOG";
    }

    @Override
    public void deliver(EmailMessage message) {
        log.info("EMAIL STUB [{}] to={} subject=\"{}\"\n{}",
                message.kind(), message.recipient(), message.subject(), message.body());
    }
}
