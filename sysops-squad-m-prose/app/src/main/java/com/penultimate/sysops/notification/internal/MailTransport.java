package com.penultimate.sysops.notification.internal;

import com.penultimate.sysops.notification.EmailMessage;

/** How an email leaves the system: real SMTP or a logging stub. */
interface MailTransport {

    /** Short channel name recorded with each notification, for example "SMTP" or "LOG". */
    String channel();

    /** Delivers the message, throwing on failure. */
    void deliver(EmailMessage message);
}
