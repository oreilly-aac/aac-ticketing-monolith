package sysops.survey.template;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Maintains the reusable survey templates: create one, replace its questions, and choose which
 * template is the default that goes out when a ticket is completed.
 */
@Service
public class SurveyTemplates {

    private static final Logger log = LoggerFactory.getLogger(SurveyTemplates.class);

    private final SurveyTemplateRepository repository;
    private final Clock clock;

    @Autowired
    public SurveyTemplates(SurveyTemplateRepository repository) {
        this(repository, Clock.systemUTC());
    }

    SurveyTemplates(SurveyTemplateRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<SurveyTemplate> listTemplates() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<SurveyTemplate> findTemplate(long id) {
        return repository.findById(id);
    }

    /** The template a new survey is built from; empty when no template is marked as the default. */
    @Transactional(readOnly = true)
    public Optional<SurveyTemplate> findDefaultTemplate() {
        return repository.findDefault();
    }

    /** Creates a template. The first template ever created becomes the default automatically. */
    @Transactional
    public SurveyTemplate create(SurveyTemplateInput input) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        boolean isDefault = repository.findDefault().isEmpty();
        long id = repository.insert(input.name().trim(), isDefault, now);
        repository.replaceQuestions(id, input.questions());
        log.info("Created survey template {} '{}' with {} questions", id, input.name().trim(), input.questions().size());
        return repository.findById(id).orElseThrow();
    }

    /** Replaces the name and the whole question set; empty when the template is unknown. */
    @Transactional
    public Optional<SurveyTemplate> update(long id, SurveyTemplateInput input) {
        if (repository.updateName(id, input.name().trim(), OffsetDateTime.now(clock)) == 0) {
            return Optional.empty();
        }
        repository.replaceQuestions(id, input.questions());
        log.info("Updated survey template {} '{}' with {} questions", id, input.name().trim(), input.questions().size());
        return repository.findById(id);
    }

    /** Makes the template the default; empty when the template is unknown. */
    @Transactional
    public Optional<SurveyTemplate> makeDefault(long id) {
        if (!repository.exists(id)) {
            return Optional.empty();
        }
        repository.setDefault(id, OffsetDateTime.now(clock));
        log.info("Survey template {} is now the default", id);
        return repository.findById(id);
    }
}
