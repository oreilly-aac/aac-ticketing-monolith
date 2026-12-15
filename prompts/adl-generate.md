# ADL arm, generate step: Generate the Sysops Squad M Monolith - WITH ADL

## Your task

Build a working, deployable trouble-ticket system called "Sysops Squad M".
Deliver a system that compiles, runs, and satisfies every functional requirement
below.

## Mandatory technology stack

- Modular monolith in a single mono-repo
- Java, built with Maven (current LTS); include the Maven Wrapper (`mvnw`,
  `mvnw.cmd`, `.mvn/wrapper/`) so the project builds and tests with only a JDK
  installed - no separate Maven install. Local commands use `./mvnw`
- Use the LATEST stable, mutually-compatible GA releases of every dependency and
  build/test plugin. Verify current versions at generation time (do NOT pin from
  memory), and prefer the newest MAJOR version unless it is genuinely incompatible
  with the target JDK - do not fall back to an older major just because it is more
  familiar or the previous long-term-support line. A stale pin (for example an
  older framework major whose bundled mocking/test libraries predate the running
  JDK) breaks the build on a current JDK.
- PostgreSQL for persistence
- React single-page app for the UI (clean and simple)
- Containerized with a multi-stage Dockerfile, buildable with `docker build` alone
- Deployable to any generic Kubernetes cluster via a Helm chart, with no
  dependency on any specific CI system, GitOps controller, or private registry
- Email delivery via a simple SMTP or email stub

## Portability and deployment contract

This system must build and run for anyone on a generic Kubernetes cluster, with no
knowledge of any particular delivery pipeline.

- The DEFAULT build is local: `docker build` produces a runnable image tagged for
  local use (loadable into kind or minikube). No registry is required.
- The image registry, repository, and tag are configurable via build/environment
  settings and mirrored as Helm values (`image.repository`, `image.tag`), so a
  consumer can retarget the build and deployment at any registry (for example a
  private Harbor or ghcr.io) WITHOUT editing source or manifests.
- Keep versioning simple and generic: a plain image tag (default `latest`). Do NOT
  add SemVer, git-tag release automation, or any versioning pipeline.
- Provide a kind or minikube quickstart proving the whole system runs with no
  external services beyond what the chart installs or documents.
- Do NOT assume an Ingress controller or the Kubernetes Gateway API. Expose the UI
  and API through a ClusterIP Service and document access via `kubectl
  port-forward`, which works identically on any cluster. A NodePort is an
  acceptable alternative, but port-forward is preferred for portability.
- Do NOT hardcode registry endpoints, cluster hostnames, or any
  environment-specific delivery mechanism (GitOps controllers, CI runners, private
  registry URLs) into the application source or the default manifests.
- The chart must come up on a stock kind, minikube, or Docker Desktop cluster exactly
  as the README prints it, and generation does not get to deploy it, so guard the two
  mistakes a render cannot catch: run the application container as a numeric non-root
  user and group in the Dockerfile (`USER 1001:1001`, for example), never a named user,
  because Kubernetes refuses to start a `runAsNonRoot` container whose image user is a
  name; and give each workload (the app, PostgreSQL, any mail sink) selector labels that
  no other workload in the chart carries, so that no Service ever routes to another
  workload's pods.

## Domain context

Penultimate Electronics sells electronics and offers support plans. When a
customer has a problem, they file a trouble ticket. The system finds a field
expert near the customer, assigns the ticket, notifies the customer, routes the
ticket to the expert's mobile device, tracks expert availability, and closes the
ticket.

## Functional requirements

1. Customer Registration / Profile Update
   - Fields: Customer ID (short generated UUID), Name, City and State
     (location), Email.
   - Support many customers and many tickets.
2. Create Ticket
   - Input: Customer ID, problem description.
   - Place the ticket on a work queue tagged with the customer's location.
3. Assignment
   - Match an available expert to the ticket by location.
   - Seed one or two experts in the database.
4. Notification
   - Email the customer that an expert has been assigned.
5. Ticket Routing
   - "Upload" the ticket to the expert's mobile device. Stub this by emailing
     the expert at wmrichards1@gmail.com (Expert ID 1).
6. Expert Status
   - Update the expert's status in the database: assigned or available.
7. Ticket Completion
   - Mark the ticket complete in the database.

## User interface

Provide one clean, simple single-page web UI, organized into three clearly
labeled areas, that talks to the REST API on the same origin:

- Customers: register a customer and update a profile; list customers.
- Tickets: create a ticket for a customer; list tickets with their status;
  assign a ticket; complete a ticket.
- Experts: list experts with their current status; update an expert's status.

Keep it minimal and functional: no authentication and no design system. The three areas
are tabs, labeled exactly Customers, Tickets and Experts, and the page header reads
Sysops Squad M; the book prints screenshots of this UI, so those names are fixed. Use a
dark theme by default (dark background, light text) and ship a light theme as well, a real
palette with white or near-white surfaces and dark text, not inverted colors. Three ways
to get light, all of which must work: a small toggle in the header that persists in
localStorage; the query parameter ?theme=light on any page, which wins over the stored
choice for that load; and the Helm value ui.theme (dark or light, default dark), which the
container exposes to the page so a whole deployment can be installed light with
--set ui.theme=light. Every screen must render correctly in both themes.

Punctuation in every file you write is ASCII. Never emit an em dash (U+2014) or an en
dash (U+2013), in Markdown, code comments, string literals, UI text or filenames; use a
plain hyphen, or rephrase with a comma, a colon, parentheses, or two sentences.

## Architecture definition (ADL)

This system's architecture is specified in the Architecture Definition Language
(ADL) below. The ADL is the source of truth for the system's structure. Your
source code's directory and package structure MUST match it: high-level packages
are domains and subdomains, leaf packages are components. A `DEFINE ... AS name`
clause gives the logical name and, after `AS`, the physical package segment.

Use `sysops` as the root package (the system's physical name), so a component
such as Ticket Routing lives at `sysops.ticketing.assignment.routing`.

```
FILENAME: sysops_domains_primary.adl
DESCRIPTION Define Domains
CATEGORY Structural
DEFINE SYSTEM Sysops Squad M AS sysops
  DEFINE DOMAIN Ticketing AS ticketing
  DEFINE DOMAIN Customer AS customer
ASSERT(CLASSES are only CONTAINED within SUBDOMAINS within DOMAINS)
```

```
FILENAME: sysops_customer_domain.adl
DESCRIPTION Define Customer Domain
CATEGORY Structural
DEFINE SYSTEM Sysops Squad M AS sysops
  DEFINE DOMAIN Customer AS customer
    DEFINE COMPONENT Customer Registration AS registration
    DEFINE COMPONENT Customer Profile AS profile

ASSERT(CLASSES are only CONTAINED within COMPONENTS)

ASSERT(Customer Registration has NO DEPENDENCY ON other components)
ASSERT(Customer Profile has NO DEPENDENCY ON other components)
```

```
FILENAME: sysops_ticketing_domain.adl
DESCRIPTION Define Ticketing Domain
CATEGORY Structural
DEFINE SYSTEM Sysops Squad M AS sysops
  DEFINE DOMAIN Ticketing AS ticketing
    DEFINE COMPONENT Ticket Creation AS creation
    DEFINE COMPONENT Ticket Queue AS ticket_queue
    DEFINE COMPONENT Ticket Completion AS completion
    DEFINE SUBDOMAIN Assignment AS assignment
      DEFINE COMPONENT Ticket Assignment AS assign_expert
      DEFINE COMPONENT Customer Notification AS customer_notification
      DEFINE COMPONENT Ticket Routing AS routing
      DEFINE COMPONENT Expert Status AS expert_status

ASSERT(CLASSES are only CONTAINED within COMPONENTS and SUBDOMAINS)

ASSERT(Ticket Creation IS ONLY DEPENDENT ON Ticket Queue)
ASSERT(Ticket Queue IS ONLY DEPENDENT ON Ticket Assignment)
ASSERT(Ticket Completion IS ONLY DEPENDENT ON Expert Status)
ASSERT(Ticket Assignment IS ONLY DEPENDENT ON Customer Notification, Ticket Routing, Expert Status)
ASSERT(Customer Notification has NO DEPENDENCY ON other components)
ASSERT(Ticket Routing has NO DEPENDENCY ON other components)
ASSERT(Expert Status has NO DEPENDENCY ON other components)
```

## Architecture governance requirements

In addition to the acceptance criteria below:

- Place every Java class in the domain, subdomain, or component package named in
  the ADL, and nowhere else.
- Honor the dependency assertions exactly. A component may depend only on the
  components the ADL permits. A component marked "has NO DEPENDENCY ON other
  components" must not depend on any other component.
- The customer's location travels ON the queue message from Ticket Creation
  through Ticket Queue into the Assignment subdomain. The Assignment subdomain
  matches an expert from that message and must not reach into the Customer
  domain's data directly.
- Generate executable fitness functions from this ADL using ArchUnit (JUnit),
  one test per ASSERT. Wire them into the Maven build so they run during the
  test phase, and make the build fail when the implementation violates the ADL.
  On a conforming implementation these fitness functions pass alongside the rest
  of the unit tests.
- Compile every `CONTAINED within` assertion with subpackage containment: a class is
  contained within a unit when it resides in that unit's package or any subpackage of it.
  Implement each as an ArchUnit `resideInAnyPackage` rule whose allowed packages carry the
  `..` suffix (for example `sysops.ticketing.assignment.routing..`), never as an
  exact-package match.
- Compile the `CLASSES are only CONTAINED within COMPONENTS and SUBDOMAINS` assertion as
  a small family of tests, all in the test package `adl`, because the book prints their
  names and the ArchUnit failure text they produce: a system-level test named exactly
  `SysopsDomainsPrimaryAdlTest` whose method `classesAreOnlyContainedWithinDomains` asserts
  that every class under `sysops..` resides in a declared domain package (`sysops.customer..`
  or `sysops.ticketing..`), with an ArchUnit `because` reason stating that the ADL allows no
  class to float at the system level; and one test per domain, named exactly
  `SysopsCustomerDomainAdlTest` and `SysopsTicketingDomainAdlTest`, asserting that every
  class inside that domain resides in one of its declared leaf components or subdomains.
- Document in the README how to run the ADL fitness functions.

## Acceptance criteria

- The Maven build succeeds and unit tests pass.
- `docker build` succeeds.
- The Helm chart renders cleanly (`helm lint` and `helm template`) and would deploy the
  app plus its PostgreSQL with ClusterIP + `kubectl port-forward` access, no ingress or
  Gateway API. Do NOT stand up a cluster or run the system to finish generation:
  deploying and exercising the seven workflows is the reader's optional step, documented
  in the README. Generation is complete once the build and tests pass and the chart
  renders.
- Ship it as a normal open-source repository (the repository this lands in already carries an Apache License 2.0 `LICENSE` at its root, so do not write one)
  file at the repository root, and a top-level README with the FULL build, deploy,
  and app-access instructions:
  - Build: the Maven build and `docker build` (and loading the image into
    kind/minikube).
  - Deploy: `helm install` on a generic cluster and on kind/minikube, plus the
    registry override for targeting a private registry.
  - Access: how to reach the UI and the API with `kubectl port-forward` (no
    ingress or Gateway API assumed), with the exact commands and URLs.
  - Exercise: step-by-step instructions to run each of the seven workflows.

Do not ask clarifying questions about code organization.
