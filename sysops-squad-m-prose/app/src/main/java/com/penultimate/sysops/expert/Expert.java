package com.penultimate.sysops.expert;

import java.time.Instant;

/** Read model of a field expert. */
public record Expert(
        long id,
        String name,
        String email,
        String city,
        String state,
        ExpertStatus status,
        Instant updatedAt) {

    public String location() {
        return city + ", " + state;
    }
}
