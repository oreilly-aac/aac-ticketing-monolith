package adl;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Fitness functions compiled from {@code sysops_ticketing_domain.adl}.
 *
 * <pre>
 * DEFINE DOMAIN Ticketing AS ticketing
 *   DEFINE COMPONENT Ticket Creation AS creation
 *   DEFINE COMPONENT Ticket Queue AS ticket_queue
 *   DEFINE COMPONENT Ticket Completion AS completion
 *   DEFINE SUBDOMAIN Assignment AS assignment
 *     DEFINE COMPONENT Ticket Assignment AS assign_expert
 *     DEFINE COMPONENT Customer Notification AS customer_notification
 *     DEFINE COMPONENT Ticket Routing AS routing
 *     DEFINE COMPONENT Expert Status AS expert_status
 * ASSERT(CLASSES are only CONTAINED within COMPONENTS and SUBDOMAINS)
 * ASSERT(Ticket Creation IS ONLY DEPENDENT ON Ticket Queue)
 * ASSERT(Ticket Queue IS ONLY DEPENDENT ON Ticket Assignment)
 * ASSERT(Ticket Completion IS ONLY DEPENDENT ON Expert Status)
 * ASSERT(Ticket Assignment IS ONLY DEPENDENT ON Customer Notification, Ticket Routing, Expert Status)
 * ASSERT(Customer Notification has NO DEPENDENCY ON other components)
 * ASSERT(Ticket Routing has NO DEPENDENCY ON other components)
 * ASSERT(Expert Status has NO DEPENDENCY ON other components)
 * </pre>
 */
@DisplayName("ADL: sysops_ticketing_domain.adl")
class SysopsTicketingDomainAdlTest {

    private static JavaClasses classes;

    @BeforeAll
    static void importClasses() {
        classes = AdlPackages.productionClasses();
    }

    @Test
    @DisplayName("ASSERT(CLASSES are only CONTAINED within COMPONENTS and SUBDOMAINS)")
    void classesAreOnlyContainedWithinComponentsAndSubdomains() {
        classes().that().resideInAPackage(AdlPackages.TICKETING_DOMAIN)
                .should().resideInAnyPackage(
                        AdlPackages.TICKET_CREATION,
                        AdlPackages.TICKET_QUEUE,
                        AdlPackages.TICKET_COMPLETION,
                        AdlPackages.ASSIGNMENT_SUBDOMAIN)
                .because("every class in the Ticketing domain must live inside one of its components "
                        + "(creation, ticket_queue, completion) or its Assignment subdomain (assignment)")
                .check(classes);
    }

    @Test
    @DisplayName("ASSERT(Ticket Creation IS ONLY DEPENDENT ON Ticket Queue)")
    void ticketCreationIsOnlyDependentOnTicketQueue() {
        noClasses().that().resideInAPackage(AdlPackages.TICKET_CREATION)
                .should().dependOnClassesThat()
                .resideInAnyPackage(AdlPackages.componentsOtherThan(AdlPackages.TICKET_CREATION, AdlPackages.TICKET_QUEUE))
                .because("the ADL asserts that Ticket Creation IS ONLY DEPENDENT ON Ticket Queue")
                .check(classes);
    }

    @Test
    @DisplayName("ASSERT(Ticket Queue IS ONLY DEPENDENT ON Ticket Assignment)")
    void ticketQueueIsOnlyDependentOnTicketAssignment() {
        noClasses().that().resideInAPackage(AdlPackages.TICKET_QUEUE)
                .should().dependOnClassesThat()
                .resideInAnyPackage(AdlPackages.componentsOtherThan(AdlPackages.TICKET_QUEUE, AdlPackages.TICKET_ASSIGNMENT))
                .because("the ADL asserts that Ticket Queue IS ONLY DEPENDENT ON Ticket Assignment")
                .check(classes);
    }

    @Test
    @DisplayName("ASSERT(Ticket Completion IS ONLY DEPENDENT ON Expert Status)")
    void ticketCompletionIsOnlyDependentOnExpertStatus() {
        noClasses().that().resideInAPackage(AdlPackages.TICKET_COMPLETION)
                .should().dependOnClassesThat()
                .resideInAnyPackage(AdlPackages.componentsOtherThan(AdlPackages.TICKET_COMPLETION, AdlPackages.EXPERT_STATUS))
                .because("the ADL asserts that Ticket Completion IS ONLY DEPENDENT ON Expert Status")
                .check(classes);
    }

    @Test
    @DisplayName("ASSERT(Ticket Assignment IS ONLY DEPENDENT ON Customer Notification, Ticket Routing, Expert Status)")
    void ticketAssignmentIsOnlyDependentOnCustomerNotificationTicketRoutingAndExpertStatus() {
        noClasses().that().resideInAPackage(AdlPackages.TICKET_ASSIGNMENT)
                .should().dependOnClassesThat()
                .resideInAnyPackage(AdlPackages.componentsOtherThan(AdlPackages.TICKET_ASSIGNMENT,
                        AdlPackages.CUSTOMER_NOTIFICATION, AdlPackages.TICKET_ROUTING, AdlPackages.EXPERT_STATUS))
                .because("the ADL asserts that Ticket Assignment IS ONLY DEPENDENT ON Customer Notification, "
                        + "Ticket Routing, Expert Status")
                .check(classes);
    }

    @Test
    @DisplayName("ASSERT(Customer Notification has NO DEPENDENCY ON other components)")
    void customerNotificationHasNoDependencyOnOtherComponents() {
        noClasses().that().resideInAPackage(AdlPackages.CUSTOMER_NOTIFICATION)
                .should().dependOnClassesThat()
                .resideInAnyPackage(AdlPackages.componentsOtherThan(AdlPackages.CUSTOMER_NOTIFICATION))
                .because("the ADL asserts that Customer Notification has NO DEPENDENCY ON other components")
                .check(classes);
    }

    @Test
    @DisplayName("ASSERT(Ticket Routing has NO DEPENDENCY ON other components)")
    void ticketRoutingHasNoDependencyOnOtherComponents() {
        noClasses().that().resideInAPackage(AdlPackages.TICKET_ROUTING)
                .should().dependOnClassesThat()
                .resideInAnyPackage(AdlPackages.componentsOtherThan(AdlPackages.TICKET_ROUTING))
                .because("the ADL asserts that Ticket Routing has NO DEPENDENCY ON other components")
                .check(classes);
    }

    @Test
    @DisplayName("ASSERT(Expert Status has NO DEPENDENCY ON other components)")
    void expertStatusHasNoDependencyOnOtherComponents() {
        noClasses().that().resideInAPackage(AdlPackages.EXPERT_STATUS)
                .should().dependOnClassesThat()
                .resideInAnyPackage(AdlPackages.componentsOtherThan(AdlPackages.EXPERT_STATUS))
                .because("the ADL asserts that Expert Status has NO DEPENDENCY ON other components")
                .check(classes);
    }
}
