# D4 Increment 1 evidence matrix

The [submitted D3](../../Submitted%20D3/COMP2300_D3.pdf), Tables 21–24 and Appendix D, defines the eight Sprint 1 tasks, 24 points and 56 forecast person-hours. The original evidence plan was recorded on 4 December. The tests below ran on revision `6ba5863` that day. They establish technical results for the candidate. Team acceptance is tracked separately.

## Sprint 1 requirement-to-test trace

D3 story numbers identify implementation stories. Points and hours in this table are forecasts.

| Task, D3 story, points / hours | Observable requirement | Executed check and result |
| --- | --- | --- |
| T1.1 · US-01 · 3 / 7 | AT01 accepts valid category quantities, including zero and the maximum. Invalid input preserves the draft. | `acceptedQuantityPartitions` and `rejectedQuantityPartitions` exercise 0, 1, 1,000,000, −0.01 and 1,000,000.01. The desktop blank and nonnumeric cases restored focus and wrote no row. [Domain checks][acceptance] · [Desktop transcript][keyboard] |
| T1.2 · US-01 · 3 / 7 | AT02 computes a value only for a compatible factor with provenance. | `submittedD3SyntheticElectricityOracleCarriesItsOwnProvenance` checks 120 × 0.820 = 98.40 kg CO₂e. `rejectsFactorsWithIncompatibleUnitsOrMissingEvidence` rejects an incompatible denominator or blank boundary. A factorless repair produces an unavailable estimate. [Domain checks][acceptance] |
| T1.3 · US-02/09 · 3 / 7 | AT03 protects a necessary choice without changing its physical estimate. | `protectionWithholdsAdviceWhilePreservingTheExactEstimate` compares otherwise identical records. The protected household record retained its estimate through desktop save, advice inspection and reopen. [Domain checks][acceptance] · [Desktop transcript][keyboard] |
| T1.4 · US-03/04 · 3 / 7 | AT02 exposes rate, metric, denominator, source, reference year, geography, boundary and status. | The fixture test checks the saved metadata. A separate manual factor stayed user-supplied in preview, CSV and inspector. [Domain checks][acceptance] · [Desktop transcript][keyboard] |
| T1.5 · US-07 · 3 / 7 | DP5 records a repair without inventing a numerical saving. | `repairRecordsQuantityWithoutImpliedSavings` retains one item and checks the missing numeric value. The interactive route saved a repair/reuse entry. [Domain checks][acceptance] · [Desktop transcript][keyboard] |
| T1.6 · US-12 · 5 / 12 | AT04/09 preserve committed records after failure, allow one successful retry, and read existing data. | `failedSaveLeavesCommittedRecordsAndRetryAddsExactlyOne` checks the retry. Separate cases read legacy CRLF files, reject duplicates and damaged metadata, and force atomic fallback and pre-replacement failure on a real temporary file. The desktop failure preserved the draft and earlier records. [Persistence checks][storage] · [Desktop transcript][keyboard] |
| T1.7 · US-13 · 3 / 7 | DP3 keeps the critical entry, correction and confirmation journey keyboard accessible. | Tab and Space submitted a draft, exposed validation and returned focus. At 780 × 670 the entry controls fit horizontally and the preview remained reachable by scrolling. [Desktop transcript][keyboard] · [Viewport check](evidence/minimum-viewport.txt) |
| T1.8 · Setup · 1 / 2 | Rebuild the increment and demonstrate the packaged application on both developers’ machines at team acceptance. | The clean Linux build passed 34 JUnit tests and 10 smoke checks. The extracted Linux launcher opened the D4 window and stayed running through the 12-second probe. The team-laptop and peer-review gates remain open. [Build](evidence/build-verification.txt) · [Archive](evidence/archive-verification.txt) · [T1.8 tracker evidence](../D3/evidence/d3-sprint-1-tracker.md) |

[acceptance]: https://git.soton.ac.uk/am31g25/comp2300carbon/-/blob/6ba5863afefb22f9f8e6797976b0d57a44683554/New/application/src/test/java/in/carbon/core/D4AcceptanceTest.java
[storage]: https://git.soton.ac.uk/am31g25/comp2300carbon/-/blob/6ba5863afefb22f9f8e6797976b0d57a44683554/New/application/src/test/java/in/carbon/core/WorkspacePersistenceTest.java
[keyboard]: evidence/keyboard-acceptance.txt

## Evidence checkpoint, 4 December 2026

| Criterion | Delivered evidence | Open evidence |
| --- | --- | --- |
| Design | [Architecture delta](architecture.md), report UML and save workflow, D1–D3 design lineage, and [review dispositions](council/2026-12-04-review.md) | Incorporate formal marker feedback when released. |
| Application | [Preview](evidence/02-protected-household-preview.png), [reopened record](evidence/04-reopened-household-record.png), [keyboard evidence](usability-evidence.md) and [extracted archive launch](evidence/archive-verification.txt) | Current archive execution on Windows and macOS, and human acceptance. |
| Testing | [34 passing JUnit tests and core smoke](evidence/build-verification.txt), [display-backed keyboard checks](evidence/keyboard-acceptance.txt), and [minimum viewport](evidence/minimum-viewport.txt) | AT09 checks real fallback replacement and a failure before replacement. Recovery during a non-atomic move and after a crash remains open. |
| Planning | [Dated tracker observations and changes](sprint-1-review.md), report forecast, and [Sprint 2 plan](sprint-2-plan.md) | Record actual remaining points and teammate decisions during Sprint 1. |

## Sprint acceptance checkpoint

The 2 and 4 December checks found seven tasks To do and T1.8 in Review. No points qualified as Done. The 4 December engineering decisions fixed the provenance labels and exercised write recovery. Both observations precede the 25 January–5 February sprint. The 24-point forecast and its 12-point midpoint therefore remain the comparison for the team's dated check-ins. [Original tracker snapshot](../D3/evidence/d3-sprint-1-tracker.md) · [Engineering decisions](sprint-1-review.md)

At the next acceptance check, Keshav can attach the D4 revision, archive hash and observed launch outcome for each team laptop to issue 8. Arnav can record the review decision there. Only after the gate is met does T1.8 remove one point from the sprint balance. The same dated evidence rule applies to the other seven tasks. [Recorded tracker and milestone](../D3/evidence/d3-sprint-1-tracker.md)

The original D4 ZIP replayed its bundled core and desktop keyboard checks on
5 December against the extracted JAR. This adds package-level evidence for
T1.8 and reproduces the linked verification cases. [Exact ZIP rerun](evidence/packaged-rerun.txt).

The accessibility follow-up extends T1.7 with a guided entry route and
explicit keyboard navigation. Use its candidate-specific focus, help and
small-window checks when assessing the updated build.
[D4 follow-up and acceptance gates](../experience/trajectory.md#d4--find-and-finish-the-core-flow)

## Release check on 13 December 2026

[Packaged checks](evidence/winter-verification.txt) use the D4 launcher scope
and the shared [Java 21 build](../experience/evidence/winter-build.txt) at
`84bde46`. Earlier archive checks describe the earlier builds. Engineering
checks do not close the planned sprint or count towards accepted points.
