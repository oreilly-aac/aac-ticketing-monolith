package adl;

import java.util.ArrayList;
import java.util.List;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

/**
 * The physical package names declared by the ADL ({@code DEFINE ... AS name}), shared by the
 * fitness functions. Every pattern carries the {@code ..} suffix: a class is contained within a
 * unit when it resides in that unit's package or any subpackage of it.
 */
final class AdlPackages {

    static final String SYSTEM = "sysops..";

    // sysops_domains_primary.adl
    static final String CUSTOMER_DOMAIN = "sysops.customer..";
    static final String TICKETING_DOMAIN = "sysops.ticketing..";

    // sysops_customer_domain.adl
    static final String CUSTOMER_REGISTRATION = "sysops.customer.registration..";
    static final String CUSTOMER_PROFILE = "sysops.customer.profile..";

    // sysops_ticketing_domain.adl
    static final String TICKET_CREATION = "sysops.ticketing.creation..";
    static final String TICKET_QUEUE = "sysops.ticketing.ticket_queue..";
    static final String TICKET_COMPLETION = "sysops.ticketing.completion..";
    static final String ASSIGNMENT_SUBDOMAIN = "sysops.ticketing.assignment..";
    static final String TICKET_ASSIGNMENT = "sysops.ticketing.assignment.assign_expert..";
    static final String CUSTOMER_NOTIFICATION = "sysops.ticketing.assignment.customer_notification..";
    static final String TICKET_ROUTING = "sysops.ticketing.assignment.routing..";
    static final String EXPERT_STATUS = "sysops.ticketing.assignment.expert_status..";

    /** Every COMPONENT in the system; the unit of the dependency assertions. */
    static final List<String> ALL_COMPONENTS = List.of(
            CUSTOMER_REGISTRATION,
            CUSTOMER_PROFILE,
            TICKET_CREATION,
            TICKET_QUEUE,
            TICKET_COMPLETION,
            TICKET_ASSIGNMENT,
            CUSTOMER_NOTIFICATION,
            TICKET_ROUTING,
            EXPERT_STATUS);

    private AdlPackages() {
    }

    /** Production classes of the whole system (tests excluded). */
    static JavaClasses productionClasses() {
        return new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("sysops");
    }

    /** All components other than {@code self} and the {@code allowed} ones: the packages a component must not touch. */
    static String[] componentsOtherThan(String self, String... allowed) {
        List<String> forbidden = new ArrayList<>(ALL_COMPONENTS);
        forbidden.remove(self);
        forbidden.removeAll(List.of(allowed));
        return forbidden.toArray(String[]::new);
    }
}
