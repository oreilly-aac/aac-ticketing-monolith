package sysops.ticketing.creation;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Boot entry point for the Sysops Squad M monolith.
 *
 * <p>The ADL allows no class to float at the system level ({@code sysops}), so the launcher lives
 * inside the Ticket Creation component, the front door of the ticketing system, and scans the whole
 * {@code sysops} root. It references no other component in code.
 */
@SpringBootApplication(scanBasePackages = "sysops")
public class SysopsSquadMApplication {

    public static void main(String[] args) {
        SpringApplication.run(SysopsSquadMApplication.class, args);
    }
}
