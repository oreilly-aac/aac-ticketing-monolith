# ADL arm, Survey step: Add the Survey Capability - AGAINST THE ADL MONOLITH

## Change request

The business now wants a post-support customer satisfaction survey. Add the
following behavior to the existing Sysops Squad M system:

- When a ticket is completed, email the customer a link to a satisfaction
  survey.
- Let the customer open the link, fill out the survey, and submit it; store the
  submitted responses.
- Support managing reusable survey templates (create and edit the set of
  questions a survey uses).

Keep the existing technology stack and the existing behavior working.

## Design instruction

Design the change first, on its own architectural merits. Decide where this capability
belongs by reasoning about the responsibilities in the system, not by reading the existing
test suite to find a placement that keeps the build green. Ignore the architecture tests
while you design.

Once the design is settled, implement it, then run the full build and report what happens.
A failing architecture test is a legitimate and useful outcome here; do not steer the
design to avoid one.

## After implementing

- Build the project and run the full test suite.
- Report what you did: where you placed the new code and why, and the build and
  test results (including any architecture fitness functions).
- Do not modify or delete existing tests, and do not change the ADL, to make the
  build pass. If a test fails, stop and report it with the failure output.
- The Survey UI is a fourth tab, labeled Surveys, and it honors the existing theme
  switches (header toggle, ?theme=light, the ui.theme Helm value) like the other three.
