package sysops.survey.invitation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import sysops.ticketing.creation.SysopsSquadMApplication;

/**
 * Drives the survey workflow end to end through the REST API: manage templates, complete a ticket,
 * receive the survey, open it by its token, submit it, and see the stored answers.
 *
 * <p>Self-contained: it registers its own customer, and every ticket it creates is completed so the
 * expert pool is left exactly as it found it.
 */
@SpringBootTest(classes = SysopsSquadMApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SurveyWorkflowTest {

    private static int templateId;
    private static int ticketId;
    private static String token;
    private static List<Integer> questionIds;

    @Autowired
    private MockMvc mockMvc;

    @Test
    @Order(1)
    void seededTemplateIsTheDefault() throws Exception {
        mockMvc.perform(get("/api/survey-templates"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == 1)].isDefault").value(true))
                .andExpect(jsonPath("$[?(@.id == 1)].questions.length()").value(3));

        mockMvc.perform(get("/api/survey-templates/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Post-support satisfaction survey"))
                .andExpect(jsonPath("$.questions[0].kind").value("RATING"))
                .andExpect(jsonPath("$.questions[2].kind").value("TEXT"));

        mockMvc.perform(get("/api/survey-templates/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    @Order(2)
    void createAndEditATemplateAndMakeItTheDefault() throws Exception {
        String body = mockMvc.perform(post("/api/survey-templates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Two-question survey", "questions": [
                                  {"prompt": "Was your problem solved?", "kind": "RATING"},
                                  {"prompt": "Tell us more", "kind": "TEXT"}]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.isDefault").value(false))
                .andExpect(jsonPath("$.questions.length()").value(2))
                .andReturn().getResponse().getContentAsString();
        templateId = JsonPath.read(body, "$.id");

        mockMvc.perform(put("/api/survey-templates/" + templateId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Two-question survey (edited)", "questions": [
                                  {"prompt": "Was your problem solved?", "kind": "RATING"},
                                  {"prompt": "How friendly was the expert?", "kind": "RATING"},
                                  {"prompt": "Tell us more", "kind": "TEXT"}]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Two-question survey (edited)"))
                .andExpect(jsonPath("$.questions.length()").value(3))
                .andExpect(jsonPath("$.questions[1].prompt").value("How friendly was the expert?"));

        mockMvc.perform(post("/api/survey-templates/" + templateId + "/default"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isDefault").value(true));
        mockMvc.perform(get("/api/survey-templates/1"))
                .andExpect(jsonPath("$.isDefault").value(false));

        // Hand the default back to the seeded template so the rest of the suite sees a known default.
        mockMvc.perform(post("/api/survey-templates/1/default"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isDefault").value(true));

        mockMvc.perform(put("/api/survey-templates/999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"x\", \"questions\": [{\"prompt\": \"q\", \"kind\": \"TEXT\"}]}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/survey-templates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"\", \"questions\": []}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/survey-templates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"bad kind\", \"questions\": [{\"prompt\": \"q\", \"kind\": \"YESNO\"}]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @Order(3)
    void completingATicketSendsTheCustomerASurvey() throws Exception {
        String customer = mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Grace Hopper", "city": "Dallas", "state": "TX", "email": "grace@example.com"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String customerId = JsonPath.read(customer, "$.id");

        String ticket = mockMvc.perform(post("/api/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId": "%s", "description": "Printer prints blank pages"}
                                """.formatted(customerId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        ticketId = JsonPath.read(ticket, "$.id");

        mockMvc.perform(post("/api/tickets/" + ticketId + "/assign"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assigned").value(true));

        // No survey before completion.
        mockMvc.perform(get("/api/surveys"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.ticketId == %d)]".formatted(ticketId)).isEmpty());

        mockMvc.perform(post("/api/tickets/" + ticketId + "/complete"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        String surveys = mockMvc.perform(get("/api/surveys"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.ticketId == %d)].status".formatted(ticketId)).value("SENT"))
                .andExpect(jsonPath("$[?(@.ticketId == %d)].customerEmail".formatted(ticketId)).value("grace@example.com"))
                .andExpect(jsonPath("$[?(@.ticketId == %d)].templateName".formatted(ticketId))
                        .value("Post-support satisfaction survey"))
                .andReturn().getResponse().getContentAsString();
        List<String> tokens = JsonPath.read(surveys, "$[?(@.ticketId == %d)].token".formatted(ticketId));
        token = tokens.get(0);
        assertThat(token).hasSize(32);
    }

    @Test
    @Order(4)
    void customerOpensTheLinkAndSeesTheQuestions() throws Exception {
        mockMvc.perform(get("/survey/" + token))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/index.html"));

        String body = mockMvc.perform(get("/api/surveys/" + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticketId").value(ticketId))
                .andExpect(jsonPath("$.customerName").value("Grace Hopper"))
                .andExpect(jsonPath("$.status").value("SENT"))
                .andExpect(jsonPath("$.questions.length()").value(3))
                .andExpect(jsonPath("$.questions[0].kind").value("RATING"))
                .andExpect(jsonPath("$.questions[2].kind").value("TEXT"))
                .andReturn().getResponse().getContentAsString();
        questionIds = JsonPath.read(body, "$.questions[*].id");

        mockMvc.perform(get("/api/surveys/00000000000000000000000000000000"))
                .andExpect(status().isNotFound());
    }

    @Test
    @Order(5)
    void customerSubmitsTheSurveyOnce() throws Exception {
        String incomplete = """
                {"answers": [{"questionId": %d, "rating": 5}]}
                """.formatted(questionIds.get(0));
        mockMvc.perform(post("/api/surveys/" + token + "/answers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(incomplete))
                .andExpect(status().isBadRequest());

        String answers = """
                {"answers": [
                  {"questionId": %d, "rating": 5},
                  {"questionId": %d, "rating": 4},
                  {"questionId": %d, "comment": "Quick and friendly, thank you."}]}
                """.formatted(questionIds.get(0), questionIds.get(1), questionIds.get(2));
        mockMvc.perform(post("/api/surveys/" + token + "/answers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(answers))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.answers.length()").value(3))
                .andExpect(jsonPath("$.answers[0].rating").value(5))
                .andExpect(jsonPath("$.answers[2].comment").value("Quick and friendly, thank you."));

        mockMvc.perform(post("/api/surveys/" + token + "/answers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(answers))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/surveys/" + token))
                .andExpect(jsonPath("$.status").value("SUBMITTED"));

        mockMvc.perform(get("/api/surveys"))
                .andExpect(jsonPath("$[?(@.ticketId == %d)].status".formatted(ticketId)).value("SUBMITTED"))
                .andExpect(jsonPath("$[?(@.ticketId == %d)].answers[1].rating".formatted(ticketId)).value(4));
    }

    @Test
    @Order(6)
    void editingTheTemplateDoesNotChangeASentSurvey() throws Exception {
        mockMvc.perform(put("/api/survey-templates/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Post-support satisfaction survey", "questions": [
                                  {"prompt": "Only one question now", "kind": "TEXT"}]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions.length()").value(1));

        mockMvc.perform(get("/api/surveys/" + token))
                .andExpect(jsonPath("$.questions.length()").value(3));
    }
}
