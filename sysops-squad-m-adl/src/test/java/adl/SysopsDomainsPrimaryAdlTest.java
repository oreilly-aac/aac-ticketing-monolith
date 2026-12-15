package adl;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import com.tngtech.archunit.core.domain.JavaClasses;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Fitness functions compiled from {@code sysops_domains_primary.adl}.
 *
 * <pre>
 * DEFINE SYSTEM Sysops Squad M AS sysops
 *   DEFINE DOMAIN Ticketing AS ticketing
 *   DEFINE DOMAIN Customer AS customer
 * ASSERT(CLASSES are only CONTAINED within SUBDOMAINS within DOMAINS)
 * </pre>
 */
@DisplayName("ADL: sysops_domains_primary.adl")
class SysopsDomainsPrimaryAdlTest {

    private static JavaClasses classes;

    @BeforeAll
    static void importClasses() {
        classes = AdlPackages.productionClasses();
    }

    @Test
    @DisplayName("ASSERT(CLASSES are only CONTAINED within SUBDOMAINS within DOMAINS)")
    void classesAreOnlyContainedWithinDomains() {
        classes().that().resideInAPackage(AdlPackages.SYSTEM)
                .should().resideInAnyPackage(AdlPackages.CUSTOMER_DOMAIN, AdlPackages.TICKETING_DOMAIN)
                .because("the ADL allows no class to float at the system level: every class must live inside "
                        + "a declared domain (Customer AS customer, Ticketing AS ticketing)")
                .check(classes);
    }
}
