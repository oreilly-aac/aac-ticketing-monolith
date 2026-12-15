package com.penultimate.sysops.expert;

import jakarta.validation.constraints.NotNull;

/** Payload for updating an expert's status. */
public record ExpertStatusRequest(@NotNull ExpertStatus status) {
}
