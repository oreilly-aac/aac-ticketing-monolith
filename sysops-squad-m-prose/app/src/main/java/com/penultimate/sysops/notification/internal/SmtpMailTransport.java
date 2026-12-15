package com.penultimate.sysops.notification.internal;

import com.penultimate.sysops.notification.EmailMessage;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

/** Real SMTP delivery, used whenever Spring Boot has configured a JavaMailSender (spring.mail.host). */
class SmtpMailTransport implements MailTransport {

    private final JavaMailSender sender;
    private final String from;

    SmtpMailTransport(JavaMailSender sender, String from) {
        this.sender = sender;
        this.from = from;
    }

    @Override
    public String channel() {
        return "SMTP";
    }

    @Override
    public void deliver(EmailMessage message) {
        var mail = new SimpleMailMessage();
        mail.setFrom(from);
        mail.setTo(message.recipient());
        mail.setSubject(message.subject());
        mail.setText(message.body());
        sender.send(mail);
    }
}
