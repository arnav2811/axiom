# D4 increment 1 evidence plan

Created on 4 December 2026 before changing the application. The authoritative
baseline is the submitted D3 PDF, pp. 26–31 and Appendix D, archived at
[Submitted D3](../../Submitted%20D3/COMP2300_D3.pdf). Its Sprint 1 forecast is
24 points / 56 person-hours. The assessed deliverable is Increment 1.
The earlier D4 draft used a different 28-point allocation. Use the submitted
D3 baseline and collect new execution evidence.

| D4 criterion | Distinction evidence planned | Acceptance gate |
| --- | --- | --- |
| **Design** | D2 design principles mapped into D3 contracts and the D4 architecture delta. Dependency and save/failure sequence diagrams, and justified adaptations with alternatives. | The JavaFX boundary remains separate from the headless core. Composition wires the store interface explicitly. Provenance and protection have one enforceable interpretation. Design and acceptance tests cite the same contracts. |
| **Application** | Compiled Java 21 / JavaFX increment, observed synthetic electricity and repair journeys, restart, protected advice, validation and keyboard accessibility. A runnable offline archive includes dependencies for its tested platform. | Synthetic 120 kWh × 0.820 produces 98.40 kg CO₂e with illustrative status. Missing rates and descriptive records stay explicit. Protected choices retain the estimate and suppress optional advice. Failed saves preserve the draft and the last committed state. |
| **Testing** | Deterministic unit and integration tests linked to D3 AT01–AT04 and AT09 where in scope, real JavaFX keyboard smoke, clean Maven output, coverage evidence and extracted-archive launch. | Reproduce from a clean build. Capture observed outcomes, test assertions and limitations. Keep system smoke evidence separate from user testing. |
| **Planning** | Submitted 24-point forecast with a dated observed checkpoint and a distinction between work verified by Codex and acceptance by the team. Issue/commit links, explicit changes and a detailed Sprint 2 with owners, cost, dependencies and exit checks. | Derive the burndown chart from dated evidence, preserving missing periods. Do not create January–February activity in advance or infer it from existing drafts. Link each delivered result to the Sprint 1 task. |

## Sprint 1 scope and evidence mapping

| D3 task | Scope | Planned evidence |
| --- | --- | --- |
| T1.1 (3 pt / 7 h) | Category, unit and numeric partitions | Domain boundaries and keyboard validation |
| T1.2 (3 / 7) | Numeric estimate and unavailable state | Exact decimal oracle and live JavaFX inspection |
| T1.3 (3 / 7) | Protected choice | Identical estimate with guard on/off and no protected-action prompt |
| T1.4 (3 / 7) | Provenance | Source, status, geography, year, metric, denominator, boundary and formula |
| T1.5 (3 / 7) | Descriptive repair/reuse | Store and reload a record with unavailable emissions |
| T1.6 (5 / 12) | Local persistence | Legacy CSV, duplicate rejection, failure injection and single successful retry |
| T1.7 (3 / 7) | Boundary, policy and keyboard checks | Automated regression results and observed focus/entry path |
| T1.8 (1 / 2) | Build reproducibility | Tool versions, build log, archived dependencies and offline launch |

The D4 assessment is for the first increment. Retain existing later-mode
compatibility while keeping optional later interactions outside the packaged
D4 surface. The university GitLab project remains the assessment reference.
Prior feedback used here is the documented D3 setup and design review and
the submitted D3 acceptance contracts. Add any official D3 marker feedback
to the review record when available.

## Evidence checkpoint, 4 December 2026

| Criterion | Delivered evidence | Open evidence |
| --- | --- | --- |
| Design | [Architecture delta](architecture.md), report UML and save workflow, D1–D3 design lineage, and [review dispositions](council/2026-12-04-review.md) | Incorporate formal marker feedback when released. |
| Application | [Preview](evidence/02-protected-household-preview.png), [reopened record](evidence/04-reopened-household-record.png), [keyboard evidence](usability-evidence.md) and [extracted archive launch](evidence/archive-verification.txt) | Current archive execution on Windows and macOS, and human acceptance. |
| Testing | [34 passing JUnit tests and core smoke](evidence/build-verification.txt), [display-backed keyboard checks](evidence/keyboard-acceptance.txt), and [minimum viewport](evidence/minimum-viewport.txt) | AT09 checks real fallback replacement and a failure before replacement. Recovery during a non-atomic move and after a crash remains open. |
| Planning | [Dated tracker observations and changes](sprint-1-review.md), report forecast, and [Sprint 2 plan](sprint-2-plan.md) | Record actual remaining points and teammate decisions during Sprint 1. |
