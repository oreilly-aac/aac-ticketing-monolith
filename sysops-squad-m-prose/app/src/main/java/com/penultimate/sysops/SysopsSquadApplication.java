package com.penultimate.sysops;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Sysops Squad M: a modular monolith. Each top-level package below this one
 * (customer, expert, ticket, notification, web, shared) is an application module.
 * Only the types in a module's root package are its public API; everything under
 * {@code internal} is private to the module. The boundaries are verified by
 * {@code ModularityTests}.
 */
@SpringBootApplication
public class SysopsSquadApplication {

    public static void main(String[] args) {
        SpringApplication.run(SysopsSquadApplication.class, args);
    }
}
