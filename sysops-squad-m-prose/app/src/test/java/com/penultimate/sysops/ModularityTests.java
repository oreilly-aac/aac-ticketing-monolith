package com.penultimate.sysops;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/**
 * Verifies the modular monolith: no cyclic dependencies between modules and no
 * access to another module's {@code internal} package.
 */
class ModularityTests {

    @Test
    void modulesAreWellFormed() {
        ApplicationModules.of(SysopsSquadApplication.class).verify();
    }
}
