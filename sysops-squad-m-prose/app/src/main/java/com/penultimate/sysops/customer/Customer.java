package com.penultimate.sysops.customer;

import java.time.Instant;

/** Read model of a customer. The id is a short generated identifier (8 hex characters). */
public record Customer(
        String id,
        String name,
        String city,
        String state,
        String email,
        Instant createdAt,
        Instant updatedAt) {

    /** Location tag used to queue and route tickets, for example "Atlanta, GA". */
    public String location() {
        return city + ", " + state;
    }
}
