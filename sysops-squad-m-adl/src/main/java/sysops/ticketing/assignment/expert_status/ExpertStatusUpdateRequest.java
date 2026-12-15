package sysops.ticketing.assignment.expert_status;

import jakarta.validation.constraints.NotNull;

/** Payload for updating an expert's status. */
public record ExpertStatusUpdateRequest(@NotNull ExpertAvailability status) {
}
