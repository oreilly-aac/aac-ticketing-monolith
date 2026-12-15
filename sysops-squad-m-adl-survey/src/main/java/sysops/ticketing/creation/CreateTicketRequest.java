package sysops.ticketing.creation;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Payload for creating a trouble ticket. */
public record CreateTicketRequest(
        @NotBlank @Size(max = 8) String customerId,
        @NotBlank @Size(max = 2000) String description) {
}
