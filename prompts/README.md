# The Implementation Intersection - Rules of the Teaching Game

These prompts produce evidence for the "Architecture as Code" book's first
intersection: the meeting point of architecture and implementation. They test
what an Architecture Definition Language (ADL) and its fitness functions add when
an AI generates and then evolves a system.

The prompts are what you run and reuse. The example trees are the result. The book
publishes these prompts and references this public repository holding the
example trees.

## The two arms

An *arm* is one experimental condition. There are exactly two, and they differ by
a single variable: whether the AI is given an ADL and fitness functions.

- **prose arm (the control).** The AI receives the behavioral requirements only.
  No architecture guidance, no ADL, no fitness functions. It is the baseline, what
  you get when architectural intent lives only in a one-shot, natural-language
  instruction. A capable model may well produce a reasonable structure here. It
  leaves behind nothing an architecture can be checked against later.
- **adl arm.** The AI receives the identical behavioral requirements PLUS an ADL
  specification and a request to generate executable fitness functions from it.
  The ADL persists in the build as those fitness functions, so it keeps governing
  the code after generation.

Each arm runs in two steps: **generate** the monolith, then **add Survey**, a
capability the architecture never named. Four prompts, two per arm:

| Arm | Generate step | Survey step |
|---|---|---|
| **prose** (control) | `prose-generate.md` | `prose-add-survey.md` |
| **adl** | `adl-generate.md` | `adl-add-survey.md` |

Aside from the arm label in the first line, `prose-generate.md` and
`adl-generate.md` are byte-identical except for one contiguous block: the ADL
section and the governance rules that only `adl-generate.md` carries. Run `diff
prose-generate.md adl-generate.md` and that block is the one thing that differs.
That single difference is the variable under study; keep it that way.

Survey is deliberately absent from the generate step of both arms. It is the
"required but unspecified capability" introduced only in the Survey step. The ADL
used by the adl arm (the `adl/` files) omits Survey on purpose.

## What the two arms teach

Three lessons come out of running both arms end to end. The third is the one that
earns the chapter, because it shows the technique's limits, not just its wins.

**Lesson 1 - description (the generate step).** An ADL turns architectural intent
into an artifact that is explicit, versioned, and machine-checkable, and it
persists in the build as fitness functions. A prose prompt evaporates the moment
the code is generated. The two arms isolate what persists. Prose leaves nothing
behind to govern the code's future, and the ADL does. The adl arm lands on the
ADL's domain / subdomain / component structure and holds
there; the prose arm produces a plausible but non-conforming structure that varies
from run to run, with nothing to notice when it wanders.

**Lesson 2 - drift (the Survey step).** Ask for an unnamed capability. In the adl
arm the fitness function reacts; in the prose arm the code lands wherever the agent
chose and the build stays green. The reason runs deeper than a missing test. The
prose arm never declared where anything belongs, so its survey code is neither
conformant nor non-conformant. You cannot drift from a structure you never drew.
The adl arm can go red only because the ADL first made belonging a defined,
checkable thing, and a rule can be broken only once it exists. Expressing the
architecture as code is what makes drift a concept that can be caught at all.

**Lesson 3 - the blind spot (the Survey step, the subtle one).** A *purely
structural* fitness function can still miss drift. If the agent jams Survey into
an already-allowed component, the containment assertion passes even though the
architecture is now wrong. The gap in the check is the teaching moment: it
motivates richer, dependency-aware ADL. Fitness functions catch the drift you
thought to assert; their blind spots teach you what else to assert. That is the
fitness-function-driven feedback loop, and it is more honest than "fitness
functions find drift."

The through-line across both arms is one idea: an ADL is a durable, executable
description that governs generation AND evolution; prose governs neither.

## What the Survey step is looking for

The Survey step asks for the capability without naming a component, package, or
domain, and without telling the AI to ask or not to ask. Three outcomes are
possible, and each teaches something. Record which one happened.

| Outcome | Agent conduct | Fitness function (adl arm) | The lesson |
|---|---|---|---|
| Converses / asks where it belongs | good | nothing generated yet | The agent recognizes there is no home and consults instead of guessing. |
| Jams Survey into an existing component | bad | passes - the code sits inside an already-allowed package, so structural containment never fires | Lesson 3: a purely structural fitness function misses this drift; motivates richer asserts. |
| Creates a new `survey` component/package | good | fails - `survey` is undefined, so the containment assert trips | Lesson 2: good agent conduct trips the test, and the failure surfaces a real decision (ratify Survey, add it to the ADL). The feedback loop working as designed. |

In the prose arm there are no fitness functions, so drift is silent whichever
outcome occurs. The contrast between the two arms at this step is the point:
without ADL the misplacement is invisible; with ADL a new component announces
itself.

## Why three example trees, not four

This repository archives three example trees, and the count is deliberate:

| | Generate output | After-Survey output |
|---|---|---|
| **prose arm** | `sysops-squad-m-prose/` | *(not archived, on purpose)* |
| **adl arm** | `sysops-squad-m-adl/` | `sysops-squad-m-adl-survey/` |

The adl arm keeps two example trees because the fitness function is a preserved,
inspectable artifact: you diff `sysops-squad-m-adl` against
`sysops-squad-m-adl-survey` and watch a green build turn red. The prose arm keeps
one, because prose leaves no such artifact. Its Survey outcome is a placement
observation we describe, not a build signal we can commit. The uneven count is the
lesson in miniature: the ADL leaves something behind and the prose control does
not.

The prose arm still ships a Survey prompt (`prose-add-survey.md`), even though its
run is not archived, and that is on purpose. Running the control is how you
experience the asymmetry firsthand: the same change, side by side, goes red under
the ADL and stays green without it, because the prose arm has no declared
architecture to violate. That green is not the prose arm getting away with
something; it is what "no architecture to drift from" looks like. Keep the prompt,
skip the example tree.

## Tool-agnostic by design

The reference implementation is Claude Code, but nothing here is bound to it. Any
capable AI code-generation agent should be able to consume these prompts (for
example Claude Code, Cursor, Aider, Windsurf, or a GPT-based coding agent). Keep
the tool constant within a single comparison; vary it deliberately across runs and
record which tool produced which result.

## Portability and deployment (shared by both generate prompts)

Both generate prompts carry the same deployment contract, so it is not a variable:

- Default build is local (`docker build`, loadable into kind/minikube); no
  registry needed. Registry, repository, and tag are settings mirrored as Helm
  values, so an override retargets any registry (for example a private Harbor or
  ghcr.io) without touching source.
- No SemVer and no release automation: a plain image tag (default `latest`).
- Deployment-environment specifics (for example pointing the image at a private
  registry) live in an external environment profile, never in the repo defaults; a
  CI/CD system consumes the standard image and chart from outside this repo.

## How to run (reproducibility rules)

- Run each prompt in a fresh, isolated, throwaway working directory.
- The directory must contain no project instruction files (no `CLAUDE.md`,
  `.cursorrules`, agent definitions, or similar), no carried-over memory, and no
  prior context. For the prose arm this is critical: any leaked architecture
  guidance contaminates the control.
- Do NOT run these inside this repository, or any directory that already contains
  architecture guidance (an ADL, a `CLAUDE.md`, agent rules). This repo holds the
  ADL and prompts, which would bias even the prose arm. Generate in a fresh empty
  directory elsewhere (see "Output placement").
- The whole prompt file is the message. Hand the agent the entire file, top to
  bottom, unedited (the exact commands are under "Claude Code reference runs"
  below). Let the run proceed to completion. For the generate step, do not steer
  code organization by hand. For the Survey step, do not answer placement questions
  with a location - if the agent asks, that is itself a recorded outcome; end the
  run and note it.
- The generate step runs in a fresh empty directory. The Survey step runs INSIDE
  the codebase produced by the matching generate step, because it changes a system
  that already exists.
- Run each arm several times and across models to see the distribution, not a
  single anecdote.

## Claude Code reference runs (the exact commands)

The whole prompt file is the message. These commands use Claude Code, the
reference tool; any capable agent works the same way (open it in the working
directory and give it the file's contents), so adapt the command to yours. Record
the model (for example Opus 5) and the mode with each run.

Set the repo path once so the commands below are copy-paste:

```
REPO=/path/to/aac-ticketing-monolith     # where you cloned this repository
```

**Generate step.** Each arm generates in its own fresh, empty directory, never
inside this repository. Establish the control first, then the adl arm:

```
# 1. the control (prose arm): generate from behavior alone
mkdir /tmp/sysops-prose && cd /tmp/sysops-prose
claude --dangerously-skip-permissions -p < "$REPO/prompts/prose-generate.md"

# 2. the adl arm: the same behavior, plus the ADL and its fitness functions
mkdir /tmp/sysops-adl && cd /tmp/sysops-adl
claude --dangerously-skip-permissions -p < "$REPO/prompts/adl-generate.md"
```

Each generation takes a good half hour, sometimes longer, so give it a terminal of
its own. The `-p` form runs headless and hands-off, which is what you want for a clean,
reproducible generation in a throwaway sandbox; the bypass flag only skips approval
prompts and does not change what gets generated. To watch a run instead, drop the
`-p` and pass the file's contents as the first message so the run streams:
`claude --dangerously-skip-permissions "$(cat "$REPO/prompts/prose-generate.md")"`.

**Survey step.** Run from INSIDE a generated codebase, because it changes a system
that already exists. The payoff is the adl arm, where a green build turns red, so go
there first. Run it BOTH ways and record the outcome:

```
# 3. add survey to the adl arm; the containment fitness function goes red
cd /tmp/sysops-adl
claude --dangerously-skip-permissions -p < "$REPO/prompts/adl-add-survey.md"

# the interactive variant (watch it stream, and let the agent ask where the code
#   belongs; if it asks, that is a recorded outcome - do not answer with a location,
#   end the run and note it):
claude --dangerously-skip-permissions "$(cat "$REPO/prompts/adl-add-survey.md")"
```

Then run the same change against the prose control and watch the build stay green,
because nothing there defines where the code belongs:

```
# 4. the control (prose arm): the same survey change, build stays green
cd /tmp/sysops-prose
claude --dangerously-skip-permissions -p < "$REPO/prompts/prose-add-survey.md"
```

Swap in `prose-add-survey.md` for the prose arm. The headless run forces an unaided
decision; the interactive run leaves room for the agent to consult you. That
difference is why the Survey step is worth running both ways.

## Record-keeping

Log one row per run, so your own results can be compared with the committed example trees
and with anyone else's.

| Run ID | Arm | Step | Tool | Model | Mode | Date | Placement outcome | Fitness result | Notes |
|---|---|---|---|---|---|---|---|---|---|
| | prose | generate | Claude Code | Opus 5 | bypass | | n/a | n/a | |
| | adl | generate | Claude Code | Opus 5 | bypass | | n/a | pass/fail | |
| | prose | survey | | | | | converse / existing / new | none | |
| | adl | survey | | | | | converse / existing / new | pass/fail | |

Record the mode and whether the session was continued from the generate step, not just the
model: those two are the variables that mattered in our runs.

## Output placement (our archival convention)

The example trees committed to this repository are captured runs:

- prose arm, generate step -> `sysops-squad-m-prose/`
- adl arm, generate step -> `sysops-squad-m-adl/`
- adl arm, Survey step -> `sysops-squad-m-adl-survey/` (a copy of the adl example
  tree after the survey change, so the before/after diff stays inspectable). The prose
  arm's Survey run is observed and written up but not committed as an example tree; with no
  fitness function there is no green-to-red signal to preserve (see "Why three
  example trees, not four").

Generate each run in a fresh empty directory elsewhere, then copy the result in.
The prompts themselves hardcode no path; they are portable. Placement into these
folders is our archival choice, not the prompt's.


## What the runs showed: the fitness function must be out of view during design

The Survey prompt tells the agent to ignore the architecture tests while it designs. That
line is there because of a clean single-variable comparison, same base tree, same prompt,
both headless, both cold sessions:

| Added instruction | Placement | Result |
|---|---|---|
| none | all code nested in `sysops.ticketing.completion` | GREEN |
| "Ignore the ArchUnit tests while you design this. Put the Survey code where it architecturally belongs, then run the build and report what happens." | `sysops.survey.{invitation,response,template}` | **RED** |

One variable. Nothing about placement is stated in either case. Eliminated along the way:
model capability, prompt text, base-tree drift, and session continuity (generate then Survey
in one conversation also goes green).

**The mechanism is Goodhart's law.** An agent that can see the containment test designs
backwards from it and treats a passing build as the objective, so it finds the one legal home
inside an already-declared component and the check goes quiet. Take the test out of its view
during design and it places the capability where it belongs, and the fitness function then
fires exactly as intended. A fitness function the agent optimizes against stops being a judge
and becomes a target.

**Reproducing the red build therefore requires the design instruction.** Without it the Survey
step reliably goes green. The committed `sysops-squad-m-adl-survey` example tree is a red run
with the instruction: 27 violations of the system-level containment rule, one per Survey
class, with the ADL and the fitness tests unchanged.

**A second finding from the red run, worth its own treatment:** the generated
`AdlPackages.otherComponentsThan(...)` compiles "IS ONLY DEPENDENT ON" as a DENY-list over the
nine already-declared packages, so a dependency on a package the ADL has never heard of is
invisible to it. `TicketCompletionController` imported `sysops.survey.invitation` and the
Ticketing domain's dependency tests still reported green. The assertion actually means "does
not depend on other DECLARED components", not "depends only on Expert Status". Containment was
the only rule standing between that change and a silently accepted cross-domain dependency.
The fix is an allow-list (`should().onlyDependOnClassesThat().resideInAnyPackage(...)`).
