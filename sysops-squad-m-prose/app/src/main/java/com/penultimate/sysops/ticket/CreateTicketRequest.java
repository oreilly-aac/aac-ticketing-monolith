package com.penultimate.sysops.ticket;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Payload for filing a trouble ticket. */
public record CreateTicketRequest(
        @NotBlank @Size(max = 8) String customerId,
        @NotBlank @Size(max = 4000) String description) {
}
