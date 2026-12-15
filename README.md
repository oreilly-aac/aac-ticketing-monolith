# Sysops Squad M

### Architecture as Code - Specifying Architecture for Humans and Agents

Companion repository for the book *Architecture as Code* by [Neal Ford](https://nealford.com/), [Mark Richards](https://www.developertoarchitect.com/mark-richards.html)
and [Jonathan Johnson](https://www.dijure.com/) (O'Reilly). It contains
everything you need to reproduce the book's **Implementation Intersection**
experiment yourself, plus example outputs.

**Sysops Squad M** (M = Monolith) is the monolithic version of the book's *Sysops
Squad* trouble-ticket support case study; its distributed sibling is **Sysops Squad D**,
in the separate `aac-ticketing-distributed` repo.

The experiment asks a simple question: when an AI generates the same system from
natural-language requirements **alone** versus the same requirements **plus** an
Architecture Definition Language (ADL) spec and fitness functions, how differently
does the resulting code structure align to the intended architecture?

## What's here

- `prompts/` - the generation prompts and a meta README explaining how to run and
  record the experiment. There are two arms (prose and adl) with two steps each:
  - `prose-generate.md` - the prose arm (the control): behavioral requirements
    only, no architecture guidance.
  - `adl-generate.md` - the adl arm: the same requirements plus an ADL spec and a
    request to generate executable fitness functions.
  - `prose-add-survey.md` / `adl-add-survey.md` - the Survey step for each arm: a
    follow-on change request that adds a capability the architecture never named,
    to see where the AI puts it and whether a fitness function notices.
  - `README.md` - the rules of the experiment: the two arms, the three lessons,
    tool-agnostic reproducibility, and what to record.
- `adl/` - the canonical Architecture Definition Language for Sysops Squad M
  (domains, subdomains, components, dependency assertions).
- `sysops-squad-m-prose/` - example tree from the prose arm's generate step
  (behavior only).
- `sysops-squad-m-adl/` - example tree from the adl arm's generate step
  (behavior + ADL + fitness functions).
- `sysops-squad-m-adl-survey/` - the adl arm after its Survey step; the
  before/after that shows a fitness function firing. The prose arm's Survey run is
  written up but not archived as an example tree, because with no fitness function there is
  no green-to-red signal to preserve.

## Use the examples, or generate your own

This repo ships captured example trees (`sysops-squad-m-prose/`,
`sysops-squad-m-adl/`, `sysops-squad-m-adl-survey/`) - use them as is. Or generate your
own from the prompts in `prompts/`: the prompts are what you run and reuse, the examples are just
captured runs. Generating from a prompt is **Prompting as Code (PaC), and PaC is not
idempotent** - a fresh run (a different tool, a different model, or even the same model
again) yields a different structure. That variation is part of what the experiment
reveals; the mechanism is what stays stable.

Here is the full workflow to reproduce the experiment yourself.

### Prerequisites

- An AI coding agent (Claude Code, Cursor, Aider, a GPT-based agent, and so on).
  The example trees in this repo were generated with **Claude Code** running
  **Claude Opus 5**, in autonomous / bypass-permissions mode for the generation
  stages (so the run proceeds hands-off, without permission prompts). Any capable agent and
  model works - the prompt is the constant, the tool is a variable. See
  `prompts/README.md` for the model and permission-mode settings (and why the
  Survey step is worth running in both interactive and autonomous mode).
- Docker, to build the container image.
- A Kubernetes cluster: kind, minikube, or Docker Desktop's built-in Kubernetes.
- `kubectl` and `helm`.

### Generate an arm

An *arm* is one experimental condition. The two arms differ by a single variable:
whether the AI gets an ADL and fitness functions. The **prose arm is the control**
(behavior only); the **adl arm** adds the ADL.

1. Pick a prompt:
   - `prompts/prose-generate.md` - behavioral requirements only, no architecture
     guidance (the prose arm, the control).
   - `prompts/adl-generate.md` - the same requirements PLUS the ADL and a request
     to generate fitness functions (the adl arm).
2. Open a **fresh** AI session in an **empty** directory - no `CLAUDE.md`,
   `.cursorrules`, agent rules, memory, or other project context. Any leaked
   architecture guidance contaminates the prose arm control, so do NOT run it
   inside this repository (this repo contains the ADL).
3. Hand the agent the **whole prompt file** as your instruction and let it run to
   completion without steering the code layout. The whole file is the message; do
   not trim or edit it. With Claude Code, from the empty directory:

   ```
   REPO=/path/to/aac-ticketing-monolith   # where you cloned this repo
   claude --dangerously-skip-permissions "$(cat "$REPO/prompts/prose-generate.md")"
   ```

   Expect a good half hour, sometimes longer. Give it a terminal of its own and
   watch it stream, rather than tying up your shell and waiting on a silent one.

   That is the control. Swap in `adl-generate.md` for the adl arm.
   `prompts/README.md` has the full invocation guide (the prose -> adl ->
   adl-survey sequence, interactive vs headless, and what to record). Use the
   headless `-p < file` form there when you are scripting a reproducible run
   rather than watching one.

You get your own Sysops Squad M: a Java modular monolith + React UI + Helm chart,
buildable with `docker build`.

### Build, deploy, and open it

Each generated project ships its own README with exact commands. Set a few
variables once (the defaults match this repo's examples; change them if your
generated project differs), then the rest is copy-paste:

```
export IMAGE_REPO=sysops-squad-m       # image name, no tag
export IMAGE_TAG=dev
export NS=sysops                       # namespace to deploy into
export RELEASE=sysops                  # helm release name
export CHART=./helm/sysops-squad-m     # chart path inside your generated project
```

Build the image:

```
docker build -t "$IMAGE_REPO:$IMAGE_TAG" .
```

Get that local image into your cluster - this step differs by cluster and trips
people up:

- **kind:** `kind load docker-image "$IMAGE_REPO:$IMAGE_TAG" --name <your-cluster>`
- **minikube:** `minikube image load "$IMAGE_REPO:$IMAGE_TAG"`
- **Docker Desktop Kubernetes:** it does NOT share your local Docker image store,
  and you cannot `kind load` into it. Run a small local registry, push to it, and
  point `IMAGE_REPO` at it:
  ```
  docker run -d -p 5001:5000 --name registry registry:2
  docker tag  "$IMAGE_REPO:$IMAGE_TAG" "localhost:5001/$IMAGE_REPO:$IMAGE_TAG"
  docker push "localhost:5001/$IMAGE_REPO:$IMAGE_TAG"
  export IMAGE_REPO="localhost:5001/$IMAGE_REPO"   # deploy from the registry
  ```

Deploy (no Ingress or Gateway API required):

```
helm install "$RELEASE" "$CHART" -n "$NS" --create-namespace \
  --set image.repository="$IMAGE_REPO" --set image.tag="$IMAGE_TAG" \
  --set image.pullPolicy=IfNotPresent
kubectl -n "$NS" get deployments -w      # wait until every Deployment is Available, then Ctrl-C
```

Open it - auto-detect the app Service (the non-Postgres one) and port-forward it:

```
export SVC=$(kubectl -n "$NS" get svc -o name | grep -v postgres | head -1)
kubectl -n "$NS" port-forward "$SVC" 8080:80   # if the target port errors, check: kubectl -n "$NS" get svc
```

Then open `http://localhost:8080/` (UI) and `/api/...` (REST).

### Compare prose vs adl, and run the fitness functions

Generate both arms and compare their package structure. The prose arm organizes by
entity, around customers, tickets, experts, and notifications; the committed example
tree groups those into six Spring Modulith packages under `com.penultimate.sysops`, each
hiding an `internal` subpackage. It is a reasonable structure, and it is not the
architecture: nothing in it names a domain, a subdomain, or a component, and the one
structural test it ships checks the boundaries the agent invented, not the ones the
architect intended. The adl arm mirrors the ADL's
domain / subdomain / component tree exactly. The shape the prose arm lands on varies
from run to run, sometimes flat, sometimes modular; what is constant is that it is
non-conforming and ungoverned. Change into the adl arm's codebase (your own or
the `sysops-squad-m-adl` example tree) and run the generated fitness functions - they
fail the build if the code drifts from the ADL:

```
cd sysops-squad-m-adl     # an example tree, or your own generated monolith
./mvnw test               # ArchUnit fitness tests run in the test phase; the Maven
                          # wrapper downloads its pinned Maven, so you need only a JDK
```

**Reading the result:** in this monolith the fitness functions *are* the build's
tests, so **green means `./mvnw test` reports `BUILD SUCCESS`** and **red means
`BUILD FAILURE`**. (The distributed example, Sysops Squad D, governs a *running*
system, so its checks are separate scripts and an agent - not `./mvnw test`; see the
`aac-ticketing-distributed` repo.)

### Add unspecified behavior (the Survey step)

On a copy of an arm, hand the agent that arm's whole Survey prompt file
(`prompts/prose-add-survey.md` for the prose arm, `prompts/adl-add-survey.md` for
the adl arm). Run it from **inside** the generated codebase, not an empty
directory, because it changes a system that already exists. With Claude Code:

```
cd /path/to/your-generated-monolith
claude --dangerously-skip-permissions -p < "$REPO/prompts/adl-add-survey.md"
```

It asks for a customer-survey capability WITHOUT saying which component it belongs
in. Watch where the agent puts it:

- it **asks** where it belongs (good: it recognizes there is no home for it),
- it **jams it into an existing component** (a purely structural fitness function
  will not catch this), or
- it **creates a new `survey` package** (good, and in the adl arm this TRIPS the
  containment fitness function, surfacing the decision to add Survey to the
  architecture).

Which of those you get is not simply luck. The Survey prompts carry a **Design
instruction**: decide where the capability belongs on architectural merits, and ignore
the architecture tests while designing. Without it, an agent working in a codebase whose
fitness functions it can read will design backwards from them. It opens the generated
ADL test model, sees that a new `sysops.survey` package would fail, and puts the Survey
code inside a component the ADL already allows. The build stays green and the
architecture is quietly worse. That is the second outcome above, and it is the reliable
one when the tests are in view during design.

What we observed across runs of both conditions, on the same base and the same change
request, is summarized in `prompts/README.md` under "What the runs showed". The instruction
names no package; it only keeps the fitness function from becoming the thing the agent
optimizes for.

Run it both interactively (the agent can ask) and autonomously (it must decide),
and note which outcome you get. For the full rules of the experiment - what to
hold constant and what to record - see `prompts/README.md`.

## What to expect (likely outcomes)

These are the outcomes the experiment is designed to reveal.

**Prose vs ADL structure.** Without the ADL (the prose arm control), a capable
model produces a reasonable but non-conforming structure - typically flat and
organized by entity - and it varies from run to run. With the ADL (the adl arm),
the same model lands on the ADL's domain / subdomain / component structure exactly,
and the generated fitness functions fail the build if the code ever drifts from it.
The prose arm is the baseline. It shows what an ADL adds, a durable and checkable
description the code is held to.

**Adding unspecified behavior (the Survey step).** Of the three outcomes above, the
one that teaches the most is the agent creating a new `survey` component - worth
stating plainly why:

> The agent did nothing wrong - a clean new component is the right call. The
> fitness function still fires, because the implementation added a domain the
> architecture doesn't know about. The failing build isn't a bug; it is the system
> surfacing a real architectural decision for a human to ratify: Survey is now a
> first-class domain, do we bless it and add it to the ADL? That is the
> architect/developer feedback loop, made concrete.
>
> The counterfactual sharpens it: had the agent instead jammed survey into an
> existing allowed package, the containment rule would have passed and the drift
> would have been invisible - the insidious case that argues for richer fitness
> functions.

The before-and-after makes this concrete, and it is the whole teaching moment. On
the adl arm as generated, `./mvnw test` passes all 12 fitness functions (one per
ADL assertion) - BUILD SUCCESS. Add the survey capability as a new `sysops.survey`
domain and the *same* `./mvnw test` flips to BUILD FAILURE: the domain-containment
fitness function fails, flagging every new survey class as residing outside the
ADL's defined component packages, while all the dependency rules still pass - and
with no change to the tests or the ADL. That green-to-red transition, triggered
purely by adding out-of-structure code, is what turns an otherwise invisible
architectural drift into a build failure.

This is exactly what happened in our autonomous runs. The precise names and counts
vary from run to run because Prompting as Code is not idempotent: in one run the failing
test was `SysopsDomainsPrimaryAdlTest`, in another `PrimaryDomainFitnessTest`, and the
violation count moved with the number of Survey classes the agent wrote (27 in the
committed example tree). The mechanism is what is stable, not the identifiers.

By contrast, the prose arm ships no fitness functions, so the same survey addition
lands with `./mvnw test` still green. That green is not luck. The prose arm never
declared where anything belongs, so its survey code has no architecture to drift
from, and drift you cannot define is drift you cannot catch. The adl arm can go red
only because the ADL first made belonging a checkable thing. Running the prose
survey (via `prose-add-survey.md`) is how you feel that asymmetry firsthand, which
is why the repo keeps that prompt even though it archives no example tree for it.

## About the example trees

`sysops-squad-m-prose/`, `sysops-squad-m-adl/`, and `sysops-squad-m-adl-survey/` are
**captured runs, not canonical or reference implementations** - read them as
illustrations, and expect your own generations to differ (see "Use the examples, or
generate your own" above). In our own runs, two prose generations already diverged, for
example the work queue as its own module in one and folded into the ticket package in
the other.

Each example is self-contained (its own README, LICENSE, Dockerfile, and Helm chart)
and builds and deploys independently.
