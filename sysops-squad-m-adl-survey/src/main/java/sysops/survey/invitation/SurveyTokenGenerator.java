package sysops.survey.invitation;

import java.util.UUID;

import org.springframework.stereotype.Component;

/** Generates the unguessable token that identifies a survey on its emailed link: 32 hex characters. */
@Component
public class SurveyTokenGenerator {

    public static final int LENGTH = 32;

    public String next() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
