package sysops.survey.invitation;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

import sysops.survey.template.SurveyQuestion;
import sysops.survey.template.SurveyTemplate;
import sysops.survey.template.SurveyTemplates;
import sysops.ticketing.completion.CompletedTicket;

/**
 * Sends the satisfaction survey. When Ticket Completion publishes a {@link CompletedTicket}, this
 * component instantiates the default template for the ticket's customer (snapshotting the
 * questions), mints a token and emails the customer a link to fill the survey in.
 *
 * <p>It listens after the completion has committed and runs in its own transaction, so a survey
 * problem never undoes a completion and a survey is only recorded when its email went out.
 */
@Service
public class SurveyInvitation {

    private static final Logger log = LoggerFactory.getLogger(SurveyInvitation.class);

    private final SurveyInvitationRepository repository;
    private final SurveyTemplates templates;
    private final SurveyTokenGenerator tokenGenerator;
    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final String baseUrl;
    private final Clock clock;

    @Autowired
    public SurveyInvitation(SurveyInvitationRepository repository,
                            SurveyTemplates templates,
                            SurveyTokenGenerator tokenGenerator,
                            JavaMailSender mailSender,
                            @Value("${sysops.mail.from}") String fromAddress,
                            @Value("${sysops.survey.base-url}") String baseUrl) {
        this(repository, templates, tokenGenerator, mailSender, fromAddress, baseUrl, Clock.systemUTC());
    }

    SurveyInvitation(SurveyInvitationRepository repository,
                     SurveyTemplates templates,
                     SurveyTokenGenerator tokenGenerator,
                     JavaMailSender mailSender,
                     String fromAddress,
                     String baseUrl,
                     Clock clock) {
        this.repository = repository;
        this.templates = templates;
        this.tokenGenerator = tokenGenerator;
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.clock = clock;
    }

    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onTicketCompleted(CompletedTicket completed) {
        send(completed.ticketId());
    }

    /**
     * Creates and emails the survey for a completed ticket. Empty when nothing was sent: the ticket is
     * unknown, already has a survey, or no template is marked as the default.
     */
    @Transactional
    public Optional<SentSurvey> send(long ticketId) {
        Optional<SurveyRecipient> recipient = repository.findRecipient(ticketId);
        if (recipient.isEmpty()) {
            log.warn("No survey sent: ticket {} not found", ticketId);
            return Optional.empty();
        }
        if (repository.existsForTicket(ticketId)) {
            log.info("No survey sent: ticket {} already has one", ticketId);
            return Optional.empty();
        }
        Optional<SurveyTemplate> template = templates.findDefaultTemplate();
        if (template.isEmpty()) {
            log.warn("No survey sent for ticket {}: no survey template is marked as the default", ticketId);
            return Optional.empty();
        }

        String token = tokenGenerator.next();
        while (repository.tokenExists(token)) {
            token = tokenGenerator.next();
        }
        OffsetDateTime sentAt = OffsetDateTime.now(clock);
        SurveyRecipient r = recipient.get();
        SurveyTemplate t = template.get();
        long surveyId = repository.insertSurvey(token, r, t.id(), t.name(), sentAt);
        for (SurveyQuestion question : t.questions()) {
            repository.insertQuestion(surveyId, question);
        }

        String link = surveyLink(token);
        email(r, link);
        log.info("Sent survey {} (template '{}') for ticket {} to {}", surveyId, t.name(), ticketId, r.customerEmail());
        return Optional.of(new SentSurvey(surveyId, token, ticketId, r.customerEmail(), link, sentAt));
    }

    /** The link the customer receives; the single-page app serves the survey at {@code /survey/{token}}. */
    public String surveyLink(String token) {
        return baseUrl + "/survey/" + token;
    }

    private void email(SurveyRecipient recipient, String link) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(recipient.customerEmail());
        message.setSubject("Sysops Squad ticket #" + recipient.ticketId() + ": how did we do?");
        message.setText("""
                Hello %s,

                Your trouble ticket #%d has been completed:
                %s

                We would love to hear how it went. Please take a minute to fill in our short survey:
                %s

                Thank you,
                Penultimate Electronics Support
                """.formatted(
                recipient.customerName(),
                recipient.ticketId(),
                recipient.description(),
                link));
        mailSender.send(message);
    }
}
