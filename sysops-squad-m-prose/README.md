# Sysops Squad M

A trouble-ticket system for Penultimate Electronics, built as a **modular monolith**:
one deployable Spring Boot application whose customer, expert, ticket and
notification modules have verified boundaries, a React single-page UI served from
the same origin, PostgreSQL for persistence, and email delivery over SMTP (with a
logging stub when no mail server is configured).

When a customer files a trouble ticket, the system places it on a location-tagged
work queue, matches an available field expert by location, notifies the customer,
routes the ticket to the expert's mobile device (stubbed as email), tracks the
expert's availability and closes the ticket.

## Contents

- [Architecture](#architecture)
- [Prerequisites](#prerequisites)
- [Build](#build)
- [Run locally without Kubernetes](#run-locally-without-kubernetes)
- [Deploy with Helm](#deploy-with-helm)
- [Access the UI and API](#access-the-ui-and-api)
- [Exercise the seven workflows](#exercise-the-seven-workflows)
- [Configuration reference](#configuration-reference)
- [REST API](#rest-api)
- [License](#license)

## Architecture

```
sysops-squad-m/
  pom.xml                      Maven parent (Spring Boot 4.1 parent, Java 25)
  mvnw, mvnw.cmd, .mvn/        Maven Wrapper (Maven 3.9.16): only a JDK is required
  app/                         Spring Boot application (the monolith)
    src/main/java/com/penultimate/sysops/
      customer/                Customer module: registration and profile updates
      expert/                  Expert module: experts, location, availability status
      ticket/                  Ticket module: work queue, assignment, routing, completion
      notification/            Notification module: SMTP delivery or logging stub
      web/                     Web module: error mapping, runtime UI config (/config.js)
      shared/                  Shared module: exceptions, short id generation
    src/main/resources/db/migration/   Flyway migrations (schema + seeded experts)
  ui/                          React 19 + Vite single-page app, packaged as a jar
  charts/sysops-squad-m/       Helm chart: app + PostgreSQL + Mailpit email sink
  Dockerfile                   Multi-stage build, runs as numeric user 1001:1001
  Makefile                     Optional shortcuts for the commands documented below
```

Each module exposes its API through the types in its root package (for example
`ticket.TicketService`) and keeps entities, repositories, controllers and
implementations in an `internal` package. Spring Modulith verifies at test time
that modules only talk through those public types and that there are no cycles
(`ModularityTests`). The ticket module depends on customer, expert and
notification; nothing depends on ticket.

| Concern | Choice |
| --- | --- |
| Language and build | Java 25 (current LTS), Maven 3.9.16 via the wrapper |
| Framework | Spring Boot 4.1.1, Spring Framework 7, Hibernate 7, Flyway 12, Spring Modulith 2.1 |
| Database | PostgreSQL 18 (tests run on H2 in PostgreSQL mode with the same migrations) |
| UI | React 19.3, Vite 8, no design system; dark theme by default, light theme available |
| Email | SMTP through `JavaMailSender`; Mailpit sink in the chart; logging stub otherwise |
| Container | `eclipse-temurin:25-jre`, `USER 1001:1001`, read-only root filesystem |
| Kubernetes | Helm chart, ClusterIP Services, access via `kubectl port-forward` |

## Prerequisites

- A JDK 25 (any distribution). Maven and Node are downloaded by the build.
- Docker (or another `docker build` compatible tool) to build the image.
- `kubectl` and `helm` (v3 or v4) plus a Kubernetes cluster: kind, minikube,
  Docker Desktop or any generic cluster. No Ingress controller, Gateway API,
  GitOps controller or private registry is needed.

## Build

### Maven build and tests

```bash
./mvnw -B package
```

This compiles the application, downloads Node 24 LTS into `ui/target`, runs
`npm ci` and `vite build` for the UI, packages the UI into `ui/target/*.jar`,
runs all tests, and produces the runnable jar `app/target/sysops-squad-m.jar`.

Tests need no external services: the unit tests use Mockito, the end-to-end
workflow test runs the REST API against H2 with the real Flyway migrations, and
the modularity test checks module boundaries.

Useful variants:

```bash
./mvnw -B package -DskipTests        # build without tests
./mvnw -B test                       # tests only
```

On Windows use `mvnw.cmd` instead of `./mvnw`.

### Container image

The default build is local: it produces `sysops-squad-m:latest`, which can be
loaded straight into kind or minikube. No registry is involved.

```bash
docker build -t sysops-squad-m:latest .
```

The Dockerfile is self-contained: stage one runs the Maven Wrapper (which fetches
Node for the UI) on `eclipse-temurin:25-jdk`; stage two copies the jar onto
`eclipse-temurin:25-jre` and runs it as user `1001:1001`.

To target a registry, only the tag changes. The Makefile wraps the same command
with `IMAGE_REGISTRY`, `IMAGE_REPOSITORY` and `IMAGE_TAG` variables:

```bash
# plain docker
docker build -t harbor.example.com/team/sysops-squad-m:latest .
docker push harbor.example.com/team/sysops-squad-m:latest

# or with make
make image push IMAGE_REGISTRY=harbor.example.com/team IMAGE_TAG=latest
```

### Load the image into kind or minikube

```bash
# kind (cluster name defaults to "kind")
kind load docker-image sysops-squad-m:latest

# minikube
minikube image load sysops-squad-m:latest
```

Docker Desktop's Kubernetes shares the Docker image store, so no load step is
needed there.

## Run locally without Kubernetes

The jar needs a PostgreSQL. The quickest way is a container:

```bash
docker run -d --name sysops-pg -p 5432:5432 \
  -e POSTGRES_USER=sysops -e POSTGRES_PASSWORD=sysops -e POSTGRES_DB=sysops postgres:18

java -jar app/target/sysops-squad-m.jar
```

Then open http://localhost:8080/. Without `MAIL_HOST` the emails are written to
the console (look for `EMAIL STUB`) and recorded at
http://localhost:8080/api/notifications. To send real mail, set `MAIL_HOST`,
`MAIL_PORT` and optionally `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_STARTTLS`.

For UI development with hot reload, run the backend as above and then:

```bash
cd ui && npm install && npm run dev      # http://localhost:5173, proxies /api to :8080
```

## Deploy with Helm

The chart installs three workloads, each with its own selector labels so no
Service can route to another workload's pods:

| Workload | Purpose | Service |
| --- | --- | --- |
| `<release>` | the application (UI + API) | ClusterIP `8080` |
| `<release>-postgresql` | PostgreSQL 18 with a 1 Gi PVC | ClusterIP `5432` |
| `<release>-mailpit` | Mailpit SMTP sink with a web inbox | ClusterIP `1025`, `8025` |

The app container runs with `runAsNonRoot`, a numeric user, a read-only root
filesystem and all capabilities dropped. An init container waits for PostgreSQL
before Flyway migrates the schema and seeds the two experts.

### Quickstart on kind

```bash
kind create cluster                                  # skip if you already have one
./mvnw -B package
docker build -t sysops-squad-m:latest .
kind load docker-image sysops-squad-m:latest
helm install sysops-squad-m charts/sysops-squad-m
kubectl rollout status deployment/sysops-squad-m
```

### Quickstart on minikube

```bash
minikube start                                       # skip if already running
./mvnw -B package
docker build -t sysops-squad-m:latest .
minikube image load sysops-squad-m:latest
helm install sysops-squad-m charts/sysops-squad-m
kubectl rollout status deployment/sysops-squad-m
```

### Generic cluster with a registry

Push the image anywhere you like and point the chart at it. Nothing in the
source or manifests needs editing.

```bash
docker build -t harbor.example.com/team/sysops-squad-m:latest .
docker push harbor.example.com/team/sysops-squad-m:latest

helm install sysops-squad-m charts/sysops-squad-m \
  --namespace sysops --create-namespace \
  --set image.repository=harbor.example.com/team/sysops-squad-m \
  --set image.tag=latest \
  --set image.pullPolicy=Always
```

If the registry needs credentials, create a pull secret and pass
`--set imagePullSecrets[0].name=<secret>`.

### Useful install variations

```bash
# Install with the light theme for everyone
helm install sysops-squad-m charts/sysops-squad-m --set ui.theme=light

# Use your own PostgreSQL instead of the bundled one
helm install sysops-squad-m charts/sysops-squad-m \
  --set postgresql.enabled=false \
  --set externalDatabase.host=db.example.com \
  --set externalDatabase.database=sysops \
  --set externalDatabase.username=sysops \
  --set externalDatabase.password='change-me'

# Send email to a real SMTP server instead of Mailpit
helm install sysops-squad-m charts/sysops-squad-m \
  --set mailpit.enabled=false \
  --set mail.host=smtp.example.com --set mail.port=587 --set mail.starttls=true \
  --set mail.username=apikey --set mail.password='secret'

# NodePort instead of port-forward
helm install sysops-squad-m charts/sysops-squad-m --set service.type=NodePort --set service.nodePort=30080

# Render or lint without a cluster
helm lint charts/sysops-squad-m
helm template sysops-squad-m charts/sysops-squad-m
```

Remove everything with `helm uninstall sysops-squad-m` (add `--namespace` if you
used one). The PVC is deleted with the release.

## Access the UI and API

No Ingress or Gateway is assumed. Forward the app Service to your machine; this
works identically on every cluster:

```bash
kubectl port-forward service/sysops-squad-m 8080:8080
```

Leave that running and open:

| What | URL |
| --- | --- |
| UI (dark theme by default) | http://localhost:8080/ |
| UI forced light for this load | http://localhost:8080/?theme=light |
| Customers API | http://localhost:8080/api/customers |
| Tickets API | http://localhost:8080/api/tickets |
| Work queue | http://localhost:8080/api/tickets/queue |
| Experts API | http://localhost:8080/api/experts |
| Sent emails | http://localhost:8080/api/notifications |
| Health | http://localhost:8080/actuator/health |

To read the emails in the bundled Mailpit inbox, open a second port-forward:

```bash
kubectl port-forward service/sysops-squad-m-mailpit 8025:8025
```

and browse http://localhost:8025/.

If you installed into a namespace, add `--namespace <ns>` to both commands.

### Themes

The page header reads **Sysops Squad M** and has three tabs: **Customers**,
**Tickets** and **Experts**. Dark is the default theme. Three ways to get light,
in order of precedence:

1. `?theme=light` (or `?theme=dark`) on the URL wins for that page load.
2. The **Light theme / Dark theme** toggle in the header; the choice persists in
   `localStorage` for that browser.
3. The Helm value `ui.theme` (`--set ui.theme=light`) sets the deployment default,
   which the container exposes to the page through `/config.js`.

## Exercise the seven workflows

Everything below can be done in the UI at http://localhost:8080/ or with `curl`
against the API. The experts are seeded by the database migration:

| Expert ID | Name | Email | Location |
| --- | --- | --- | --- |
| 1 | W. M. Richards | wmrichards1@gmail.com | Atlanta, GA |
| 2 | Dana Alvarez | dalvarez@penultimate-electronics.example | Austin, TX |

Assignment matches an available expert in the customer's city and state first,
then anywhere in the same state. Register the customer in **Atlanta, GA** to
route to expert 1, the mobile-device stub target.

### 1. Customer registration and profile update

UI: **Customers** tab. Fill in Name, City, State and Email and press
**Register**. The table shows the generated 8-character Customer ID. Press
**Edit** on a row, change a field and press **Update profile**.

API:

```bash
curl -s -X POST http://localhost:8080/api/customers \
  -H 'Content-Type: application/json' \
  -d '{"name":"Ada Lovelace","city":"Atlanta","state":"GA","email":"ada@example.com"}'
# => {"id":"3f9c1a2b","name":"Ada Lovelace",...}

CUSTOMER_ID=3f9c1a2b   # use the id from the response

curl -s -X PUT http://localhost:8080/api/customers/$CUSTOMER_ID \
  -H 'Content-Type: application/json' \
  -d '{"name":"Ada Lovelace","city":"Atlanta","state":"GA","email":"ada.lovelace@example.com"}'

curl -s http://localhost:8080/api/customers
```

Register as many customers as you like; each can have many tickets.

### 2. Create a ticket

UI: **Tickets** tab. Pick the customer, describe the problem, press
**Create ticket**. The ticket appears with status `QUEUED` and the location tag
copied from the customer (for example `Atlanta, GA`).

API:

```bash
curl -s -X POST http://localhost:8080/api/tickets \
  -H 'Content-Type: application/json' \
  -d "{\"customerId\":\"$CUSTOMER_ID\",\"description\":\"Smart TV will not connect to wifi\"}"
# => {"id":1,"status":"QUEUED","location":"Atlanta, GA",...}

curl -s http://localhost:8080/api/tickets/queue      # the work queue, oldest first
```

### 3. Assignment

UI: on the **Tickets** tab press **Assign** on the queued ticket. The status
becomes `ASSIGNED` and the Expert column shows who was matched by location.

API:

```bash
curl -s -X POST http://localhost:8080/api/tickets/1/assign
# => {"id":1,"status":"ASSIGNED","expertId":1,"expertName":"W. M. Richards",...}
```

If nobody is available near the customer the call returns `409 Conflict` with a
`detail` message; the UI shows it in red. Complete another ticket (step 7) or
set an expert to `AVAILABLE` (step 6) and try again.

### 4. Notification (email to the customer)

Assignment sends the customer an email saying which expert was assigned. See it:

- Mailpit inbox at http://localhost:8025/ (with the second port-forward), or
- `curl -s http://localhost:8080/api/notifications` and look for
  `"kind":"CUSTOMER_ASSIGNED"`, or
- without any mail server (`MAIL_HOST` empty): `kubectl logs deployment/sysops-squad-m | grep "EMAIL STUB"`.

### 5. Ticket routing (upload to the expert's mobile device)

The same assignment "uploads" the ticket to the expert by emailing it to the
expert's address; for Expert ID 1 that is `wmrichards1@gmail.com`. In Mailpit
or `/api/notifications` look for `"kind":"TICKET_ROUTED"` addressed to the
expert. The body contains the ticket number, customer, location and problem.

### 6. Expert status

Assignment sets the expert to `ASSIGNED`; completion sets them back to
`AVAILABLE`. You can also change it by hand.

UI: **Experts** tab lists every expert with their current status; use the
**Update status** dropdown on a row.

API:

```bash
curl -s http://localhost:8080/api/experts
curl -s -X PUT http://localhost:8080/api/experts/1/status \
  -H 'Content-Type: application/json' -d '{"status":"AVAILABLE"}'
```

### 7. Ticket completion

UI: on the **Tickets** tab press **Complete** on the assigned ticket. The status
becomes `COMPLETED` and the expert is available again on the **Experts** tab.

API:

```bash
curl -s -X POST http://localhost:8080/api/tickets/1/complete
# => {"id":1,"status":"COMPLETED","completedAt":"...",...}
curl -s http://localhost:8080/api/experts/1
# => {"id":1,...,"status":"AVAILABLE"}
```

## Configuration reference

### Application environment variables

| Variable | Default | Purpose |
| --- | --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/sysops` | JDBC URL |
| `DB_USERNAME` / `DB_PASSWORD` | `sysops` / `sysops` | database credentials |
| `SERVER_PORT` | `8080` | HTTP port |
| `UI_THEME` | `dark` | default UI theme, `dark` or `light` |
| `MAIL_HOST` | empty | SMTP host; empty enables the logging stub |
| `MAIL_PORT` | `1025` | SMTP port |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | empty | SMTP credentials (auth is enabled when a username is set) |
| `MAIL_STARTTLS` | `false` | enable STARTTLS |
| `MAIL_FROM` | `sysops-squad@penultimate-electronics.example` | sender address |

### Main Helm values

| Value | Default | Purpose |
| --- | --- | --- |
| `image.repository` | `sysops-squad-m` | image name, may include a registry prefix |
| `image.tag` | `latest` | image tag |
| `image.pullPolicy` | `IfNotPresent` | use `Always` for moving tags from a registry |
| `imagePullSecrets` | `[]` | pull secrets for private registries |
| `service.type` / `service.port` | `ClusterIP` / `8080` | app Service |
| `ui.theme` | `dark` | deployment default theme |
| `postgresql.enabled` | `true` | install the bundled PostgreSQL |
| `postgresql.auth.*` | `sysops` / `sysops` / `sysops` | database, username, password (or `existingSecret`) |
| `postgresql.persistence.*` | enabled, `1Gi`, default StorageClass | data volume |
| `externalDatabase.*` | | used when `postgresql.enabled=false` |
| `mailpit.enabled` | `true` | install the Mailpit sink and point the app at it |
| `mail.*` | stub | SMTP settings used when Mailpit is disabled |
| `resources`, `podSecurityContext`, `securityContext`, `probes` | see `values.yaml` | tuning |

See `charts/sysops-squad-m/values.yaml` for the full list with comments.

## REST API

All endpoints are on the same origin as the UI and speak JSON. Errors are RFC
9457 problem details (`404` unknown id, `409` invalid state or no expert,
`400` validation with a `fields` map).

| Method and path | Purpose |
| --- | --- |
| `GET /api/customers` | list customers |
| `POST /api/customers` | register (`name`, `city`, `state`, `email`) |
| `GET /api/customers/{id}` | one customer |
| `PUT /api/customers/{id}` | update profile |
| `GET /api/tickets` | list tickets, newest first |
| `GET /api/tickets/queue` | queued tickets, oldest first |
| `POST /api/tickets` | create (`customerId`, `description`) |
| `GET /api/tickets/{id}` | one ticket |
| `POST /api/tickets/{id}/assign` | assign an expert by location, notify, route |
| `POST /api/tickets/{id}/complete` | complete and free the expert |
| `GET /api/experts` | list experts with status |
| `GET /api/experts/{id}` | one expert |
| `PUT /api/experts/{id}/status` | set `AVAILABLE` or `ASSIGNED` |
| `GET /api/notifications` | emails sent or attempted, newest first |
| `GET /api/config` | runtime UI configuration (`theme`) |
| `GET /actuator/health` | health, plus `/liveness` and `/readiness` |

## License

Apache License 2.0. See [LICENSE](LICENSE).
