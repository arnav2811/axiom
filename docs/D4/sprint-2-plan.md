# Sprint 2 plan

**Forecast**: 15–26 February 2027, ten weekdays through the D5 deadline.
**Goal**: support repeat offline entry and inspectable household context while
preserving provenance, scope boundaries and the Sprint 1 data contract.

The plan carries forward the 22 points / 56 person-hours forecast in submitted
D3 Table 25. Arnav has 26 h and Keshav has 30 h, leaving 4 h of net capacity
unallocated. Estimates are reviewed at kickoff using the Sprint 1 carry-over.

| Item / priority | Owner | Points / hours | Dependencies | Acceptance and evidence |
| --- | --- | ---: | --- | --- |
| CR-01 / Must: contextual cost and volume | Arnav | 3 / 8 | D4 numeric/descriptive baseline | Show tariff-derived cost and modelled volume as independent, labelled quantities. Check deterministic fixtures and unavailable contexts. |
| CR-02 / Must: live factor and tariff editing | Keshav | 5 / 12 | CR-01 projection contract, D4 preview | A tariff edit changes cost only. A factor edit updates estimated emissions and preserves provenance. Cancel leaves live records and CSV untouched. |
| CR-03 / Must: local presets and repeat entry | Keshav | 3 / 10 | D4 category/unit checks | Test offline action count and time against the D2 two-action, 60-second target. Never apply an incompatible factor or scope silently. |
| CR-04 / Must: English and Plain Hindi | Arnav | 5 / 12 | Stable draft state and keys from CR-02/03 | Switch locale without clearing an in-progress form. Confirm keyboard recovery and visible text at supported layouts. |
| D3-US-05 / Must: household aggregate | Keshav | 2 / 5 | Scope and metric grouping from D4 | Keep CO₂ and CO₂e separate and the household total undivided. Unavailable records contribute no numeric total. |
| D3-US-06 / Should: categorical expansion | Keshav | 1 / 3 | Stable CR-03 and US-05 | Save two different categories consecutively in one session. Check each category-owned unit and reopen both records with the stored quantities. Defer if a Must item falls behind. |
| Integration and acceptance | Arnav | 3 / 6 | Must paths together, peer checks | Run the D4 regression suite, capture D5 evidence, reproduce the build and record peer review in the relevant issues. |
| **Total** | | **22 / 56** | | |

- **Days 1–3**: agree projection and draft interfaces. Run an exact cost/volume
  fixture before integrating CR-02. Start the offline preset and household tests.
- **Days 4–6**: check the live draft, cancellation, preset and locale flows.
  Midpoint check on day 5. If blocked work threatens the Must acceptance,
  defer US-06 and draw on the 4 h reserve for the highest-risk dependency.
- **Days 7–10**: cross-check scope, accessibility and the D4 archive regression.
  Record what was accepted, what moved and why. Carry a Must item only with
  a dated decision and revised acceptance date.

A work item enters Done once its implementation, acceptance test, documentation
and teammate review are recorded on its issue. No planned sensor, identity,
network or individual-allocation expansion is included.
