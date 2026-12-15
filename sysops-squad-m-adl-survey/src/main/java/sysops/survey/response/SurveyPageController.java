package sysops.survey.response;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves the emailed survey link. {@code /survey/{token}} is a route inside the single-page app, so
 * the request is forwarded to the app's entry page and the app reads the token from the path.
 */
@Controller
public class SurveyPageController {

    @GetMapping("/survey/{token}")
    public String surveyPage() {
        return "forward:/index.html";
    }
}
