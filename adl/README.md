# Sysops Squad M - ADL

These ADL files describe the intended logical architecture of the Sysops Squad M
modular monolith, in the Architecture Definition Language dialect defined in the
book's ADL reference. They are
the source of truth for the adl arm's generate step (`adl-generate.md`, the
ADL-guided generation) and for the fitness functions generated from them.

## Domains and components (aligned to the book's canonical Sysops model)

- Customer (`customer`): Customer Registration, Customer Profile
- Ticketing (`ticketing`): Ticket Creation, Ticket Queue, Ticket Completion
  - Assignment (subdomain, `assignment`): Ticket Assignment, Customer
    Notification, Ticket Routing, Expert Status

Physical mapping (Java): system physical name `sysops` is the root package, then
one package segment per domain / subdomain / component named by the `AS` clause,
e.g. `sysops.ticketing.assignment.assign_expert`. This matches the ArchUnit
examples in the ADL reference (BASE_PACKAGE = "sysops").

Reconciliation note: the book's canonical Assignment subdomain lists three
components (Ticket Assignment, Customer Notification, Ticket Routing). We add
`Expert Status` because it is workflow 5 in the requirements (update expert
availability to assigned or available).

## Files

- `sysops_domains_primary.adl` - the domains and top-level containment
- `sysops_customer_domain.adl` - Customer domain components and dependencies
- `sysops_ticketing_domain.adl` - Ticketing domain, Assignment subdomain,
  components, and all intra-domain dependencies

## Intentional omission: Survey

The book's canonical model includes a third domain, Survey (Send Survey, Receive
Survey, Survey Templates). It is INTENTIONALLY absent here. Survey is the
"required but unspecified capability" used in the Survey step (the `*-add-survey.md`
prompts): survey behavior is requested later without telling the AI where it
belongs, so we can observe where the AI places it and whether the fitness functions
generated from this ADL react. Because the adl arm's containment fitness function
only allows classes under `ticketing` and `customer`, a new `survey` package trips
it, which is the intended feedback-loop moment.

## Out of scope for this ADL

Data-boundary assertions (which domain may read which database or table) belong
to the distributed example, Sysops Squad D. The dependency assertions here govern
component-to-component code dependencies only, not data access. The clean design
carries the customer's location ON the queue message from Ticket Creation through
Ticket Queue into the Assignment subdomain, so Assignment never reaches into
Customer data directly; the Sysops Squad D example deliberately violates that boundary.
