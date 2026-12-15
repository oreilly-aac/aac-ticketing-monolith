# Sysops Squad M

A trouble-ticket system for Penultimate Electronics, built as a modular monolith whose structure
is governed by an Architecture Definition Language (ADL) specification and enforced by executable
fitness functions.

When a customer has a problem they file a ticket. The system tags the ticket with the customer's
location, places it on a work queue, matches an available field expert by location, emails the
customer, routes the ticket to the expert's mobile device (stubbed by email), tracks the expert's
availability, and closes the ticket. When a ticket is completed the customer is emailed a link to a
satisfaction survey; support managers maintain the reusable survey templates and see the answers.

## Contents

- [Stack](#stack)
- [Repository layout](#repository-layout)
- [Architecture (ADL)](#architecture-adl)
- [Running the ADL fitness functions](#running-the-adl-fitness-functions)
- [Build](#build)
- [Deploy](#deploy)
- [Access](#access)
- [Exercise the eight workflows](#exercise-the-eight-workflows)
- [REST API](#rest-api)
- [Configuration reference](#configuration-reference)
- [Local development without Kubernetes](#local-development-without-kubernetes)
- [License](#license)

## Stack

| Concern        | Choice                                                                 |
| -------------- | ---------------------------------------------------------------------- |
| Language       | Java 25 (current LTS), built with Maven 3.9 via the Maven Wrapper      |
| Framework      | Spring Boot 4.1 (Spring Framework 7), Spring JDBC (`JdbcClient`)       |
| Database       | PostgreSQL 18, schema managed by Flyway                                |
| Email          | Spring Mail over SMTP (Mailpit sink in the chart) or a logging stub    |
| UI             | React 19 single-page app built with Vite 8, served by the backend      |
| Tests          | JUnit 6, Mockito, AssertJ, MockMvc, ArchUnit 1.5 (ADL fitness functions) |
| Container      | Multi-stage Dockerfile, `eclipse-temurin:25-jre-alpine`, `USER 1001:1001` |
| Deployment     | Helm chart: app + PostgreSQL + Mailpit, ClusterIP, `kubectl port-forward` |

Only a JDK 25 is needed to build and test: the Maven Wrapper downloads Maven, and the
`frontend-maven-plugin` downloads Node.js and npm for the UI build.

## Repository layout

```
.
+-- adl/                      The three ADL files (source of truth for the structure)
+-- src/main/java/sysops/     The monolith, packaged exactly as the ADL declares
|   +-- customer/
|   |   +-- registration/     Customer Registration component
|   |   +-- profile/          Customer Profile component
|   +-- ticketing/
|       +-- creation/         Ticket Creation component (also hosts the Spring Boot launcher)
|       +-- ticket_queue/     Ticket Queue component
|       +-- completion/       Ticket Completion component
|       +-- assignment/       Assignment subdomain (holds the email stub configuration)
|           +-- assign_expert/           Ticket Assignment component
|           +-- customer_notification/   Customer Notification component
|           +-- routing/                 Ticket Routing component
|           +-- expert_status/           Expert Status component
|   +-- survey/                Survey domain (NOT YET declared in the ADL, see below)
|       +-- template/          Survey Template component
|       +-- invitation/        Survey Invitation component
|       +-- response/          Survey Response component
+-- src/main/resources/db/migration/   Flyway schema, expert seed data, survey schema and default template
+-- src/test/java/adl/        ADL fitness functions (ArchUnit), one test per ASSERT
+-- src/test/java/sysops/     Unit tests and the end-to-end workflow test
+-- ui/                       React single-page app (Vite)
+-- helm/sysops-squad-m/      Helm chart
+-- Dockerfile                Multi-stage image build
+-- docker-compose.yml        Optional local PostgreSQL + Mailpit + app
+-- mvnw, mvnw.cmd, .mvn/     Maven Wrapper
```

## Architecture (ADL)

The ADL in [`adl/`](adl/) defines the system `sysops` with two domains. The physical package
segment after each `AS` is the Java package; every class lives in a component or subdomain package
and nowhere else.

```
sysops
+-- customer                       DOMAIN Customer
|   +-- registration               COMPONENT Customer Registration
|   +-- profile                    COMPONENT Customer Profile
+-- ticketing                      DOMAIN Ticketing
    +-- creation                   COMPONENT Ticket Creation
    +-- ticket_queue               COMPONENT Ticket Queue
    +-- completion                 COMPONENT Ticket Completion
    +-- assignment                 SUBDOMAIN Assignment
        +-- assign_expert          COMPONENT Ticket Assignment
        +-- customer_notification  COMPONENT Customer Notification
        +-- routing                COMPONENT Ticket Routing
        +-- expert_status          COMPONENT Expert Status
```

Permitted component dependencies (everything else is forbidden):

```
Ticket Creation   --> Ticket Queue
Ticket Queue      --> Ticket Assignment
Ticket Completion --> Expert Status
Ticket Assignment --> Customer Notification, Ticket Routing, Expert Status
```

Customer Registration, Customer Profile, Customer Notification, Ticket Routing and Expert Status
depend on no other component.

### The Survey domain (not yet in the ADL)

The satisfaction survey is a third domain, `sysops.survey`, that the ADL files do not declare yet:

```
sysops
+-- survey                         DOMAIN Survey
    +-- template                   COMPONENT Survey Template    reusable templates and their questions; one is the default
    +-- invitation                 COMPONENT Survey Invitation  on ticket completion: build a survey from the default
    |                                                           template, mint a token, email the customer the link
    +-- response                   COMPONENT Survey Response    serve a survey by its token, store the answers, list results
```

Dependencies:

```
Survey Invitation --> Ticket Completion (the CompletedTicket event), Survey Template
Survey Template   --> (none)
Survey Response   --> (none)
```

Ticketing does not know surveys exist: **Ticket Completion** publishes its `CompletedTicket` as a
Spring application event and **Survey Invitation** listens after the completion has committed, in
its own transaction. The questions are copied onto the survey when it is sent, so editing a template
never changes a survey that is already out. Survey Invitation reads the customer's name and email with
a read-only `tickets JOIN customers` query (the same way Ticket Creation does); the Survey domain has
no code dependency on the Customer domain.

Because `sysops_domains_primary.adl` only declares the Customer and Ticketing domains, the fitness
function `SysopsDomainsPrimaryAdlTest.classesAreOnlyContainedWithinDomains` **fails** on every class in
`sysops.survey` until the ADL is extended with a `DEFINE DOMAIN Survey AS survey` (and a
`sysops_survey_domain.adl` with the three components and the dependency assertions above). The ADL
was deliberately left unchanged in this step so that the architecture decision is made explicitly.

How the runtime flow honors that:

1. **Ticket Creation** looks up the customer's name, email and location once (a read-only SQL query
   against the `customers` table; it has no code dependency on the Customer domain), inserts the
   ticket with status `QUEUED`, and hands a `QueuedTicket` message to **Ticket Queue**.
2. The queue message carries the customer's **location (city, state)** and contact details. It is
   persisted in the `ticket_queue` table.
3. Dispatching a queued ticket (`POST /api/tickets/{id}/assign`) hands the message to
   **Ticket Assignment** in the Assignment subdomain. Assignment matches an available expert
   purely from the location on the message via **Expert Status**, never touching customer data.
4. On a match, Ticket Assignment records the assignment on the ticket, asks **Expert Status** to
   mark the expert `ASSIGNED`, asks **Customer Notification** to email the customer, and asks
   **Ticket Routing** to "upload" the ticket to the expert's device (an email to the expert; the
   seeded Expert ID 1 is `wmrichards1@gmail.com`).
5. **Ticket Completion** marks the ticket `COMPLETED` and asks **Expert Status** to mark the
   expert `AVAILABLE` again.

Each component owns its own SQL against the shared PostgreSQL schema, so no entity classes are
shared across component boundaries. The Spring Boot launcher (`SysopsSquadMApplication`) lives in
the Ticket Creation package because the ADL allows no class at the `sysops` root; it references
no other component in code.

## Running the ADL fitness functions

Every `ASSERT` in the ADL is compiled to one ArchUnit test in `src/test/java/adl`:

| ADL file                        | Test class                       | Tests |
| ------------------------------- | -------------------------------- | ----- |
| `sysops_domains_primary.adl`    | `SysopsDomainsPrimaryAdlTest`    | `classesAreOnlyContainedWithinDomains` |
| `sysops_customer_domain.adl`    | `SysopsCustomerDomainAdlTest`    | `classesAreOnlyContainedWithinComponents`, `customerRegistrationHasNoDependencyOnOtherComponents`, `customerProfileHasNoDependencyOnOtherComponents` |
| `sysops_ticketing_domain.adl`   | `SysopsTicketingDomainAdlTest`   | `classesAreOnlyContainedWithinComponentsAndSubdomains` plus one test per dependency assertion (7) |

Containment is checked with subpackage semantics (`resideInAnyPackage("sysops.customer.registration..", ...)`),
so a class in any subpackage of a component still belongs to it. Dependency assertions are
`noClasses().that().resideInAPackage(<component>..).should().dependOnClassesThat().resideInAnyPackage(<every component the ADL does not permit>)`.

They run with the rest of the unit tests during the Maven `test` phase, and a violation fails the
build:

```bash
# everything (unit tests + ADL fitness functions)
./mvnw verify

# only the ADL fitness functions
./mvnw test -Dtest='*AdlTest' -Dui.skip=true

# a single assertion
./mvnw test -Dtest='SysopsDomainsPrimaryAdlTest#classesAreOnlyContainedWithinDomains' -Dui.skip=true
```

A violation is reported by ArchUnit with the offending class and the `because` reason, for example:

```
Architecture Violation [Priority: MEDIUM] - Rule 'classes that reside in a package 'sysops..'
should reside in any package ['sysops.customer..', 'sysops.ticketing..'], because the ADL allows
no class to float at the system level: every class must live inside a declared domain
(Customer AS customer, Ticketing AS ticketing)' was violated (1 times):
Class <sysops.Floating> does not reside in any package ['sysops.customer..', 'sysops.ticketing..']
```

## Build

### Maven build (jar, UI and all tests)

```bash
./mvnw verify
```

This downloads Maven and Node.js on first run, builds the React app into the jar, compiles, and
runs the 68 tests (unit tests, the ADL fitness functions, and two end-to-end workflow tests on an
in-memory PostgreSQL-mode H2 database). With the Survey domain in place and the ADL not yet
extended, one ADL fitness function fails (see [The Survey domain](#the-survey-domain-not-yet-in-the-adl)). The result is `target/sysops-squad-m.jar`.

Skip the UI build when only the backend changed: `./mvnw verify -Dui.skip=true`.

### Container image

```bash
docker build -t sysops-squad-m:latest .
```

Nothing else is required: the Dockerfile builds the UI (`node:24-alpine`), then the jar
(`eclipse-temurin:25-jdk-alpine` with the Maven Wrapper), and produces a runtime image based on
`eclipse-temurin:25-jre-alpine` that runs as the numeric user `1001:1001`.

Tag for a registry of your choice instead:

```bash
docker build -t harbor.example.com/sysops/sysops-squad-m:latest .
docker push harbor.example.com/sysops/sysops-squad-m:latest
```

### Load the image into a local cluster

```bash
# kind
kind load docker-image sysops-squad-m:latest

# minikube
minikube image load sysops-squad-m:latest

# Docker Desktop Kubernetes: nothing to do, the cluster shares the Docker daemon
```

## Deploy

The Helm chart installs three workloads, each with its own selector labels
(`app.kubernetes.io/component: app | postgresql | mailpit`) and ClusterIP Services:

- the application (Deployment, port 8080)
- PostgreSQL 18 (StatefulSet with a 1 Gi PersistentVolumeClaim by default)
- Mailpit (Deployment), an SMTP sink with a web inbox where the system's emails land

No Ingress or Gateway API objects are created.

### Quickstart on kind

```bash
kind create cluster --name sysops
docker build -t sysops-squad-m:latest .
kind load docker-image sysops-squad-m:latest --name sysops
helm install sysops-squad-m helm/sysops-squad-m
kubectl get pods -l app.kubernetes.io/instance=sysops-squad-m -w   # wait until 3/3 pods are Running and Ready
```

### Quickstart on minikube

```bash
minikube start
docker build -t sysops-squad-m:latest .
minikube image load sysops-squad-m:latest
helm install sysops-squad-m helm/sysops-squad-m
kubectl get pods -l app.kubernetes.io/instance=sysops-squad-m -w
```

### Any generic cluster with a registry

```bash
docker build -t harbor.example.com/sysops/sysops-squad-m:latest .
docker push harbor.example.com/sysops/sysops-squad-m:latest

helm install sysops-squad-m helm/sysops-squad-m \
  --set image.repository=harbor.example.com/sysops/sysops-squad-m \
  --set image.tag=latest
```

Add `--set imagePullSecrets[0].name=<secret>` if the registry is private, and
`--set image.pullPolicy=Always` if you keep republishing the same tag.

### Useful variations

```bash
# whole deployment in the light theme
helm install sysops-squad-m helm/sysops-squad-m --set ui.theme=light

# no persistent volume (clusters without a default StorageClass)
helm install sysops-squad-m helm/sysops-squad-m --set postgresql.persistence.enabled=false

# no Mailpit: outgoing email is written to the application log instead
helm install sysops-squad-m helm/sysops-squad-m --set mail.enabled=false

# use your own PostgreSQL
helm install sysops-squad-m helm/sysops-squad-m --set postgresql.enabled=false \
  --set postgresql.external.host=db.example.internal \
  --set postgresql.external.password=secret

# upgrade after rebuilding the image (kind/minikube: reload the image first)
helm upgrade sysops-squad-m helm/sysops-squad-m

# remove everything (add --wait; the PVC is kept by Kubernetes, delete it if you want a clean slate)
helm uninstall sysops-squad-m
kubectl delete pvc -l app.kubernetes.io/instance=sysops-squad-m
```

Render or lint without a cluster:

```bash
helm lint helm/sysops-squad-m
helm template sysops-squad-m helm/sysops-squad-m
```

## Access

Everything is reached through `kubectl port-forward`, which works identically on every cluster.

```bash
# UI and API on http://localhost:8080
kubectl port-forward svc/sysops-squad-m 8080:8080
```

- UI: <http://localhost:8080/>
- UI in the light theme for this load: <http://localhost:8080/?theme=light>
- API: <http://localhost:8080/api/customers>, <http://localhost:8080/api/tickets>,
  <http://localhost:8080/api/experts>, <http://localhost:8080/api/queue>
- Health: <http://localhost:8080/actuator/health>

The emails the system sends (customer notification, expert routing and the survey invitation) land in
Mailpit:

```bash
kubectl port-forward svc/sysops-squad-m-mailpit 8025:8025
```

- Inbox: <http://localhost:8025/>

(With the release name `sysops-squad-m` the Service names are `sysops-squad-m` and
`sysops-squad-m-mailpit`; any other release name prefixes them, and `helm install` prints the
exact commands in its notes.)

### Themes

The UI is dark by default and ships a light palette with white surfaces and dark text. Three ways
to get light, in order of precedence for a given page load:

1. `?theme=light` (or `?theme=dark`) on the URL wins for that load and is not persisted.
2. The **Light theme / Dark theme** toggle in the header; the choice persists in `localStorage`.
3. The Helm value `ui.theme` (`--set ui.theme=light`), which the container exposes to the page
   through `GET /api/ui-config`, sets the default for the whole deployment.

## Exercise the eight workflows

Use the UI at <http://localhost:8080/> (four tabs: **Customers**, **Tickets**, **Experts**,
**Surveys**) or the equivalent `curl` commands. Keep the Mailpit inbox at <http://localhost:8025/>
open to see the emails from steps 4, 5 and 8.

### 1. Customer registration / profile update

UI: **Customers** tab. Fill in Name, Email, City, State (use `Dallas`, `TX` so an expert is
nearby) and click **Register**. The new customer appears in the list with an 8-character
Customer ID. Click **Edit** on a row, change any field, and click **Save profile**.

```bash
curl -s -X POST http://localhost:8080/api/customers \
  -H 'Content-Type: application/json' \
  -d '{"name":"Ada Lovelace","city":"Dallas","state":"TX","email":"ada@example.com"}'
# {"id":"3f9a1c2b","name":"Ada Lovelace","city":"Dallas","state":"TX","email":"ada@example.com"}

curl -s http://localhost:8080/api/customers

curl -s -X PUT http://localhost:8080/api/customers/3f9a1c2b \
  -H 'Content-Type: application/json' \
  -d '{"name":"Ada Lovelace","city":"Plano","state":"TX","email":"ada.l@example.com"}'
```

### 2. Create ticket

UI: **Tickets** tab. Pick the customer, describe the problem, click **Create ticket**. The ticket
appears with status `QUEUED` and the customer's location.

```bash
curl -s -X POST http://localhost:8080/api/tickets \
  -H 'Content-Type: application/json' \
  -d '{"customerId":"3f9a1c2b","description":"Laptop will not power on"}'
# {"id":1,"customerId":"3f9a1c2b",...,"city":"Plano","state":"TX","status":"QUEUED",...}

# the ticket is on the work queue, tagged with the customer's location
curl -s http://localhost:8080/api/queue
```

### 3. Assignment

UI: **Tickets** tab, click **Assign** on the queued ticket. The status becomes `ASSIGNED` and the
expert's name appears. Matching is by location: an available expert in the same city wins,
otherwise any available expert in the same state (the seed experts are W. M. Richards in Dallas,
TX and Sam Patel in Austin, TX). If nobody is available the ticket stays queued and the UI says so.

```bash
curl -s -X POST http://localhost:8080/api/tickets/1/assign
# 200 {"ticketId":1,"assigned":true,"expertId":1,"expertName":"W. M. Richards","message":"..."}
# 409 {"ticketId":1,"assigned":false,...,"message":"No available expert for ..."} when nobody is free

# or try every queued ticket at once
curl -s -X POST http://localhost:8080/api/queue/dispatch
```

### 4. Notification

Open the Mailpit inbox at <http://localhost:8025/>. The customer's address received
"Sysops Squad ticket #1: an expert has been assigned". With `mail.enabled=false` the same
message appears in the application log instead:

```bash
kubectl logs deploy/sysops-squad-m | grep "email stub"
```

### 5. Ticket routing

In the same inbox, the expert's address (`wmrichards1@gmail.com` for Expert ID 1) received
"New ticket #1 routed to you (Plano, TX)": the stubbed upload to the expert's mobile device.
No mail leaves the cluster; Mailpit only stores it.

### 6. Expert status

UI: **Experts** tab. After step 3 the assigned expert shows `ASSIGNED`; the other shows
`AVAILABLE`. Use the **Available** / **Assigned** buttons to change a status by hand (for example
mark everyone `ASSIGNED`, then try step 3 again to see a ticket stay queued).

```bash
curl -s http://localhost:8080/api/experts
curl -s -X PUT http://localhost:8080/api/experts/2/status \
  -H 'Content-Type: application/json' -d '{"status":"ASSIGNED"}'
```

### 7. Ticket completion

UI: **Tickets** tab, click **Complete** on the assigned ticket. The status becomes `COMPLETED`
and, on the **Experts** tab, the expert is `AVAILABLE` again.

```bash
curl -s -X POST http://localhost:8080/api/tickets/1/complete
# {"ticketId":1,"expertId":1,"status":"COMPLETED","completedAt":"..."}
curl -s http://localhost:8080/api/experts/1
```

### 8. Customer satisfaction survey

Completing the ticket in step 7 also emails the customer "Sysops Squad ticket #1: how did we do?"
with a link of the form `http://localhost:8080/survey/<token>` (the host comes from the Helm value
`survey.baseUrl`). Open the link from the Mailpit inbox: the page shows the questions of the default
template, the customer rates each 1-5 or types a comment, and clicks **Submit survey**. A second
submission is refused.

UI: **Surveys** tab. The top form creates a template (name plus an ordered list of questions, each a
1-5 rating or free text); **Edit** on a template replaces its questions, **Make default** chooses
the template sent on the next completion. The **Surveys sent** table lists every survey with its
status (`SENT` or `SUBMITTED`), a link to open the survey, and **Show answers** once submitted.
The tab and the customer's survey page follow the same theme switches as the rest of the UI.

```bash
# the survey created for ticket 1, with its token
curl -s http://localhost:8080/api/surveys
# [{"id":1,"token":"431aadef...","ticketId":1,"status":"SENT","answers":[],...}]

# what the customer sees behind the link
curl -s http://localhost:8080/api/surveys/431aadef...
# {"ticketId":1,"templateName":"Post-support satisfaction survey","questions":[{"id":1,"kind":"RATING",...},...]}

# the customer submits (every question once; RATING needs rating 1-5, TEXT takes comment)
curl -s -X POST http://localhost:8080/api/surveys/431aadef.../answers \
  -H 'Content-Type: application/json' \
  -d '{"answers":[{"questionId":1,"rating":5},{"questionId":2,"rating":4},{"questionId":3,"comment":"Fast and friendly"}]}'
# {"status":"SUBMITTED","answers":[{"prompt":"...","rating":5},...]}   (409 on a second submission)

# manage templates
curl -s http://localhost:8080/api/survey-templates
curl -s -X POST http://localhost:8080/api/survey-templates \
  -H 'Content-Type: application/json' \
  -d '{"name":"Short survey","questions":[{"prompt":"Was your problem solved?","kind":"RATING"},{"prompt":"Comments","kind":"TEXT"}]}'
curl -s -X PUT http://localhost:8080/api/survey-templates/2 \
  -H 'Content-Type: application/json' \
  -d '{"name":"Short survey","questions":[{"prompt":"Was your problem solved?","kind":"RATING"}]}'
curl -s -X POST http://localhost:8080/api/survey-templates/2/default
```

## REST API

| Method | Path                              | Component             | Purpose                                  |
| ------ | --------------------------------- | --------------------- | ---------------------------------------- |
| POST   | `/api/customers`                  | Customer Registration | Register a customer (201)                |
| GET    | `/api/customers`                  | Customer Registration | List customers                           |
| GET    | `/api/customers/{id}`             | Customer Profile      | Read a profile                           |
| PUT    | `/api/customers/{id}`             | Customer Profile      | Update a profile                         |
| POST   | `/api/tickets`                    | Ticket Creation       | Create a ticket and queue it (201)       |
| GET    | `/api/tickets`                    | Ticket Creation       | List tickets with status and expert      |
| GET    | `/api/tickets/{id}`               | Ticket Creation       | Read one ticket                          |
| GET    | `/api/queue`                      | Ticket Queue          | Show the location-tagged work queue      |
| POST   | `/api/tickets/{id}/assign`        | Ticket Queue          | Dispatch one ticket to assignment (200 assigned, 409 no expert, 404 not queued) |
| POST   | `/api/queue/dispatch`             | Ticket Queue          | Dispatch every queued ticket             |
| POST   | `/api/tickets/{id}/complete`      | Ticket Completion     | Complete a ticket (409 unless ASSIGNED)  |
| GET    | `/api/experts`                    | Expert Status         | List experts with status                 |
| GET    | `/api/experts/{id}`               | Expert Status         | Read one expert                          |
| PUT    | `/api/experts/{id}/status`        | Expert Status         | Set `AVAILABLE` or `ASSIGNED`            |
| GET    | `/api/survey-templates`           | Survey Template       | List templates (default first)           |
| POST   | `/api/survey-templates`           | Survey Template       | Create a template (201); the first one becomes the default |
| GET    | `/api/survey-templates/{id}`      | Survey Template       | Read one template                        |
| PUT    | `/api/survey-templates/{id}`      | Survey Template       | Replace a template's name and questions  |
| POST   | `/api/survey-templates/{id}/default` | Survey Template    | Make the template the default            |
| GET    | `/api/surveys`                    | Survey Response       | List sent surveys with status and answers |
| GET    | `/api/surveys/{token}`            | Survey Response       | The survey behind an emailed link        |
| POST   | `/api/surveys/{token}/answers`    | Survey Response       | Submit answers (409 if already submitted, 400 if they do not fit) |
| GET    | `/survey/{token}`                 | Survey Response       | The customer's survey page (single-page app) |
| GET    | `/api/ui-config`                  | (Ticket Creation pkg) | Deployment default theme for the UI      |
| GET    | `/actuator/health`                | Spring Boot Actuator  | Health, plus `/liveness` and `/readiness` |

Validation failures return `400` and unknown IDs `404`, both as RFC 9457 problem details.

## Configuration reference

Environment variables read by the container (all set by the Helm chart):

| Variable              | Default                                      | Meaning                                   |
| --------------------- | -------------------------------------------- | ----------------------------------------- |
| `SYSOPS_DB_URL`       | `jdbc:postgresql://localhost:5432/sysops`     | JDBC URL                                  |
| `SYSOPS_DB_USERNAME`  | `sysops`                                     | Database user                             |
| `SYSOPS_DB_PASSWORD`  | `sysops`                                     | Database password                         |
| `SYSOPS_MAIL_MODE`    | `log`                                        | `log` (stub to the log) or `smtp`         |
| `SPRING_MAIL_HOST`    |                                              | SMTP host, used when mode is `smtp`       |
| `SPRING_MAIL_PORT`    |                                              | SMTP port, used when mode is `smtp`       |
| `SYSOPS_MAIL_FROM`    | `support@penultimate-electronics.example`    | Sender address                            |
| `SYSOPS_UI_THEME`     | `dark`                                       | Default UI theme (`dark` or `light`)      |
| `SYSOPS_SURVEY_BASE_URL` | `http://localhost:8080`                   | Base of the survey link in the email (`<base>/survey/<token>`) |
| `SERVER_PORT`         | `8080`                                       | HTTP port                                 |

Key Helm values (see [`helm/sysops-squad-m/values.yaml`](helm/sysops-squad-m/values.yaml) for all):

| Value                            | Default              | Meaning                                       |
| -------------------------------- | -------------------- | --------------------------------------------- |
| `image.repository`               | `sysops-squad-m`     | Image repository (any registry)               |
| `image.tag`                      | `latest`             | Image tag                                     |
| `image.pullPolicy`               | `IfNotPresent`       | Lets locally loaded images be used            |
| `ui.theme`                       | `dark`               | Default UI theme                              |
| `survey.baseUrl`                 | `http://localhost:8080` | Where customers reach the UI; used in the survey email link |
| `service.port`                   | `8080`               | ClusterIP Service port                        |
| `postgresql.enabled`             | `true`               | Install PostgreSQL in the release             |
| `postgresql.persistence.enabled` | `true`               | PVC (true) or emptyDir (false)                |
| `postgresql.external.*`          |                      | External database when `postgresql.enabled=false` |
| `mail.enabled`                   | `true`               | Install Mailpit; false = log stub             |
| `mail.external.*`                |                      | Real SMTP server when `mail.enabled=false`    |
| `app.waitForDatabase.enabled`    | `true`               | Init container that waits for PostgreSQL      |

## Local development without Kubernetes

```bash
# PostgreSQL and Mailpit on localhost
docker compose up -d postgres mailpit

# backend on :8080 with real SMTP to Mailpit (omit the mail variables to use the log stub)
SYSOPS_MAIL_MODE=smtp SPRING_MAIL_HOST=localhost SPRING_MAIL_PORT=1025 ./mvnw spring-boot:run -Dui.skip=true

# UI dev server on :5173 with hot reload, proxying /api to :8080
cd ui && npm install && npm run dev
```

Or run the whole thing from the built image: `docker compose up --build` and open
<http://localhost:8080/> (inbox at <http://localhost:8025/>).

## License

Apache License 2.0. See [LICENSE](LICENSE).
