package sysops.survey.response;

/** Raised when a submission cannot be accepted: unknown token, already submitted, or answers that do not fit the survey. */
public class SurveyResponseException extends RuntimeException {

    public enum Reason { NOT_FOUND, ALREADY_SUBMITTED, INVALID }

    private final Reason reason;

    public SurveyResponseException(String message, Reason reason) {
        super(message);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
