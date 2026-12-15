package sysops.customer.registration;

import java.util.UUID;

import org.springframework.stereotype.Component;

/** Generates the short customer ID: the first 8 hex characters of a random UUID. */
@Component
public class CustomerIdGenerator {

    public static final int LENGTH = 8;

    public String next() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, LENGTH);
    }
}
