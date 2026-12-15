package com.penultimate.sysops.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.penultimate.sysops.notification.Notification;
import com.penultimate.sysops.notification.NotificationKind;
import com.penultimate.sysops.notification.NotificationService;
import java.io.UnsupportedEncodingException;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Drives the seven functional workflows end to end through the REST API against
 * H2 with the real Flyway migrations, seed data and the logging email stub.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class TicketWorkflowIntegrationTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private NotificationService notifications;

    @Test
    void fullTicketLifecycle() {
        // 1. Customer registration and profile update
        var registered = postJson("/api/customers", """
                {"name":"Ada Lovelace","city":"Atlanta","state":"GA","email":"ada@example.com"}
                """);
        assertThat(registered).hasStatus(HttpStatus.CREATED);
        String customerId = json(registered).get("id").asString();
        assertThat(customerId).hasSize(8);

        var updated = mvc.put().uri("/api/customers/{id}", customerId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Ada Lovelace","city":"Atlanta","state":"GA","email":"ada.lovelace@example.com"}
                        """)
                .exchange();
        assertThat(updated).hasStatusOk();
        assertThat(updated).bodyJson().extractingPath("$.email").isEqualTo("ada.lovelace@example.com");

        // 2. Create ticket: queued and tagged with the customer's location
        var created = postJson("/api/tickets", """
                {"customerId":"%s","description":"Smart TV will not connect to wifi"}
                """.formatted(customerId));
        assertThat(created).hasStatus(HttpStatus.CREATED);
        assertThat(created).bodyJson().extractingPath("$.status").isEqualTo("QUEUED");
        assertThat(created).bodyJson().extractingPath("$.location").isEqualTo("Atlanta, GA");
        int ticketId = json(created).get("id").asInt();

        var queue = mvc.get().uri("/api/tickets/queue").exchange();
        assertThat(queue).hasStatusOk();
        assertThat(queue).bodyJson().extractingPath("$[0].id").asNumber().isEqualTo(ticketId);

        // 3, 4, 5, 6. Assignment by location, customer notification, routing to expert, expert status
        var assigned = mvc.post().uri("/api/tickets/{id}/assign", ticketId).exchange();
        assertThat(assigned).hasStatusOk();
        assertThat(assigned).bodyJson().extractingPath("$.status").isEqualTo("ASSIGNED");
        assertThat(assigned).bodyJson().extractingPath("$.expertId").asNumber().isEqualTo(1);
        assertThat(assigned).bodyJson().extractingPath("$.expertName").isEqualTo("W. M. Richards");

        var expert = mvc.get().uri("/api/experts/1").exchange();
        assertThat(expert).bodyJson().extractingPath("$.status").isEqualTo("ASSIGNED");

        var sent = notifications.list().stream().filter(n -> n.ticketId() != null && n.ticketId() == ticketId).toList();
        assertThat(sent).extracting(Notification::kind)
                .containsExactlyInAnyOrder(NotificationKind.CUSTOMER_ASSIGNED, NotificationKind.TICKET_ROUTED);
        assertThat(sent).extracting(Notification::recipient)
                .containsExactlyInAnyOrder("ada.lovelace@example.com", "wmrichards1@gmail.com");
        assertThat(sent).allMatch(Notification::delivered).allMatch(n -> "LOG".equals(n.channel()));

        var apiNotifications = mvc.get().uri("/api/notifications").exchange();
        assertThat(apiNotifications).hasStatusOk();

        // While expert 1 is busy, a second Atlanta ticket cannot be assigned
        var second = postJson("/api/tickets", """
                {"customerId":"%s","description":"Second problem"}
                """.formatted(customerId));
        int secondId = json(second).get("id").asInt();
        var noExpert = mvc.post().uri("/api/tickets/{id}/assign", secondId).exchange();
        assertThat(noExpert).hasStatus(HttpStatus.CONFLICT);
        assertThat(noExpert).bodyJson().extractingPath("$.detail").asString().contains("No available expert");

        // 7. Ticket completion frees the expert
        var completed = mvc.post().uri("/api/tickets/{id}/complete", ticketId).exchange();
        assertThat(completed).hasStatusOk();
        assertThat(completed).bodyJson().extractingPath("$.status").isEqualTo("COMPLETED");

        var freed = mvc.get().uri("/api/experts/1").exchange();
        assertThat(freed).bodyJson().extractingPath("$.status").isEqualTo("AVAILABLE");

        // Now the second ticket can be assigned
        var secondAssigned = mvc.post().uri("/api/tickets/{id}/assign", secondId).exchange();
        assertThat(secondAssigned).hasStatusOk();
        assertThat(secondAssigned).bodyJson().extractingPath("$.expertId").asNumber().isEqualTo(1);

        // 6. Expert status can also be set directly
        var manual = mvc.put().uri("/api/experts/2/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"ASSIGNED\"}")
                .exchange();
        assertThat(manual).hasStatusOk();
        assertThat(manual).bodyJson().extractingPath("$.status").isEqualTo("ASSIGNED");
    }

    @Test
    void validationAndNotFoundProduceProblemDetails() {
        var invalid = postJson("/api/customers", "{\"name\":\"\",\"city\":\"Atlanta\",\"state\":\"GA\",\"email\":\"nope\"}");
        assertThat(invalid).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(invalid).bodyJson().extractingPath("$.fields.name").isNotNull();
        assertThat(invalid).bodyJson().extractingPath("$.fields.email").isNotNull();

        var missing = mvc.get().uri("/api/customers/zzzzzzzz").exchange();
        assertThat(missing).hasStatus(HttpStatus.NOT_FOUND);

        var unknownCustomerTicket = postJson("/api/tickets", "{\"customerId\":\"zzzzzzzz\",\"description\":\"x\"}");
        assertThat(unknownCustomerTicket).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void uiConfigExposesTheme() {
        var script = mvc.get().uri("/config.js").exchange();
        assertThat(script).hasStatusOk();
        assertThat(script).bodyText().contains("window.SYSOPS_CONFIG").contains("\"theme\":\"dark\"");

        var json = mvc.get().uri("/api/config").exchange();
        assertThat(json).hasStatusOk();
        assertThat(json).bodyJson().extractingPath("$.theme").isEqualTo("dark");
    }

    @Test
    void healthProbesAreExposed() {
        assertThat(mvc.get().uri("/actuator/health/readiness").exchange()).hasStatusOk();
        assertThat(mvc.get().uri("/actuator/health/liveness").exchange()).hasStatusOk();
    }

    private MvcTestResult postJson(String uri, String body) {
        return mvc.post().uri(uri).contentType(MediaType.APPLICATION_JSON).content(body).exchange();
    }

    private JsonNode json(MvcTestResult result) {
        try {
            return JSON.readTree(result.getResponse().getContentAsString());
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }
}
