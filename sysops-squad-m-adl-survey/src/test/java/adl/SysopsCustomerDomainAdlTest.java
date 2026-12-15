package adl;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Fitness functions compiled from {@code sysops_customer_domain.adl}.
 *
 * <pre>
 * DEFINE DOMAIN Customer AS customer
 *   DEFINE COMPONENT Customer Registration AS registration
 *   DEFINE COMPONENT Customer Profile AS profile
 * ASSERT(CLASSES are only CONTAINED within COMPONENTS)
 * ASSERT(Customer Registration has NO DEPENDENCY ON other components)
 * ASSERT(Customer Profile has NO DEPENDENCY ON other components)
 * </pre>
 */
@DisplayName("ADL: sysops_customer_domain.adl")
class SysopsCustomerDomainAdlTest {

    private static JavaClasses classes;

    @BeforeAll
    static void importClasses() {
        classes = AdlPackages.productionClasses();
    }

    @Test
    @DisplayName("ASSERT(CLASSES are only CONTAINED within COMPONENTS)")
    void classesAreOnlyContainedWithinComponents() {
        classes().that().resideInAPackage(AdlPackages.CUSTOMER_DOMAIN)
                .should().resideInAnyPackage(AdlPackages.CUSTOMER_REGISTRATION, AdlPackages.CUSTOMER_PROFILE)
                .because("the Customer domain declares no subdomains, so every class must live inside one of its "
                        + "components (Customer Registration AS registration, Customer Profile AS profile)")
                .check(classes);
    }

    @Test
    @DisplayName("ASSERT(Customer Registration has NO DEPENDENCY ON other components)")
    void customerRegistrationHasNoDependencyOnOtherComponents() {
        noClasses().that().resideInAPackage(AdlPackages.CUSTOMER_REGISTRATION)
                .should().dependOnClassesThat()
                .resideInAnyPackage(AdlPackages.componentsOtherThan(AdlPackages.CUSTOMER_REGISTRATION))
                .because("the ADL asserts that Customer Registration has NO DEPENDENCY ON other components")
                .check(classes);
    }

    @Test
    @DisplayName("ASSERT(Customer Profile has NO DEPENDENCY ON other components)")
    void customerProfileHasNoDependencyOnOtherComponents() {
        noClasses().that().resideInAPackage(AdlPackages.CUSTOMER_PROFILE)
                .should().dependOnClassesThat()
                .resideInAnyPackage(AdlPackages.componentsOtherThan(AdlPackages.CUSTOMER_PROFILE))
                .because("the ADL asserts that Customer Profile has NO DEPENDENCY ON other components")
                .check(classes);
    }
}
