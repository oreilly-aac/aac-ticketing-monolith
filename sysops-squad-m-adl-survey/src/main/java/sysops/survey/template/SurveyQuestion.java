package sysops.survey.template;

/** One question of a survey template. {@code kind} is {@code RATING} (1 to 5) or {@code TEXT}. */
public record SurveyQuestion(long id, int position, String prompt, String kind) {
}
