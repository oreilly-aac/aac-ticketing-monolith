package sysops.ticketing.creation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

/**
 * Drives the seven functional workflows end to end through the REST API against an in-memory
 * PostgreSQL-mode H2 database, with the email stub in log mode.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SysopsSquadMWorkflowTest {

    private static String customerId;
    private static int ticketId;

    @Autowired
    private MockMvc mockMvc;

    @Test
    @Order(1)
    void registerCustomer() throws Exception {
        String body = mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Ada Lovelace", "city": "Dallas", "state": "TX", "email": "ada@example.com"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isString())
                .andExpect(jsonPath("$.name").value("Ada Lovelace"))
                .andReturn().getResponse().getContentAsString();
        customerId = JsonPath.read(body, "$.id");
        assertThat(customerId).hasSize(8);

        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == '%s')].email".formatted(customerId)).value("ada@example.com"));
    }

    @Test
    @Order(2)
    void updateCustomerProfile() throws Exception {
        mockMvc.perform(put("/api/customers/" + customerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Ada Lovelace", "city": "Plano", "state": "TX", "email": "ada.l@example.com"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city").value("Plano"))
                .andExpect(jsonPath("$.email").value("ada.l@example.com"));

        mockMvc.perform(get("/api/customers/" + customerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city").value("Plano"));

        mockMvc.perform(put("/api/customers/00000000")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Nobody", "city": "X", "state": "Y", "email": "n@example.com"}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    @Order(3)
    void createTicketPlacesItOnTheLocationTaggedQueue() throws Exception {
        String body = mockMvc.perform(post("/api/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId": "%s", "description": "Laptop will not power on"}
                                """.formatted(customerId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("QUEUED"))
                .andExpect(jsonPath("$.city").value("Plano"))
                .andExpect(jsonPath("$.state").value("TX"))
                .andReturn().getResponse().getContentAsString();
        ticketId = JsonPath.read(body, "$.id");

        mockMvc.perform(get("/api/queue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.ticketId == %d)].city".formatted(ticketId)).value("Plano"))
                .andExpect(jsonPath("$[?(@.ticketId == %d)].customerEmail".formatted(ticketId)).value("ada.l@example.com"));

        mockMvc.perform(post("/api/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId": "00000000", "description": "Unknown customer"}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    @Order(4)
    void assignTicketMatchesExpertByLocationAndUpdatesExpertStatus() throws Exception {
        // Plano, TX has no expert of its own; the state-level fallback picks the lowest available TX expert (ID 1).
        mockMvc.perform(post("/api/tickets/" + ticketId + "/assign"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assigned").value(true))
                .andExpect(jsonPath("$.expertId").value(1));

        mockMvc.perform(get("/api/tickets/" + ticketId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.expertId").value(1))
                .andExpect(jsonPath("$.expertName").value("W. M. Richards"));

        mockMvc.perform(get("/api/experts/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"));

        mockMvc.perform(get("/api/queue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.ticketId == %d)]".formatted(ticketId)).isEmpty());

        mockMvc.perform(post("/api/tickets/" + ticketId + "/assign"))
                .andExpect(status().isNotFound());
    }

    @Test
    @Order(5)
    void ticketWithNoAvailableExpertStaysQueued() throws Exception {
        mockMvc.perform(put("/api/experts/2/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"ASSIGNED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"));

        String body = mockMvc.perform(post("/api/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId": "%s", "description": "Router keeps rebooting"}
                                """.formatted(customerId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        int secondTicket = JsonPath.read(body, "$.id");

        mockMvc.perform(post("/api/tickets/" + secondTicket + "/assign"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.assigned").value(false));

        mockMvc.perform(get("/api/tickets/" + secondTicket))
                .andExpect(jsonPath("$.status").value("QUEUED"));

        mockMvc.perform(post("/api/tickets/" + secondTicket + "/complete"))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/api/experts/2/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"AVAILABLE\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/queue/dispatch"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.ticketId == %d)].expertId".formatted(secondTicket)).value(2));
    }

    @Test
    @Order(6)
    void completeTicketReleasesExpert() throws Exception {
        mockMvc.perform(post("/api/tickets/" + ticketId + "/complete"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.expertId").value(1));

        mockMvc.perform(get("/api/tickets/" + ticketId))
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        mockMvc.perform(get("/api/experts/1"))
                .andExpect(jsonPath("$.status").value("AVAILABLE"));

        mockMvc.perform(post("/api/tickets/" + ticketId + "/complete"))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/tickets/999999/complete"))
                .andExpect(status().isNotFound());
    }

    @Test
    @Order(7)
    void uiConfigExposesTheme() throws Exception {
        mockMvc.perform(get("/api/ui-config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.theme").value("dark"));
    }

    @Test
    @Order(8)
    void validationErrorsAreBadRequests() throws Exception {
        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"\", \"city\": \"\", \"state\": \"\", \"email\": \"not-an-email\"}"))
                .andExpect(status().isBadRequest());
    }
}
