# Sprint 2 progress record

The submitted D3 and [D4 Sprint 2 plan](../D4/sprint-2-plan.md) forecast
15–26 February 2027, 22 points and 56 person-hours against 60 available.
The [D5 evidence matrix](rubric-evidence-matrix.md) links work to acceptance.
Estimates use the original planned owners and remain distinct from hours
reported by those people.

| Planned owner | Item | Estimate | Technical evidence | Actual hours |
| --- | --- | ---: | --- | --- |
| Arnav | CR-01 separate context | 3 pt / 8 h | T7 cost and water partition | Awaiting contributor log |
| Arnav | CR-04 English and Plain Hindi | 5 pt / 12 h | Locale and keyboard scenario | Awaiting contributor log |
| Arnav | Integration and acceptance | 3 pt / 6 h | Clean build, D4 regression and ZIP check | Awaiting contributor log |
| Keshav | CR-02 factor and tariff edits | 5 pt / 12 h | T7 independent edit and cancellation | Awaiting contributor log |
| Keshav | CR-03 offline repeat | 3 pt / 10 h | T6 two activation path | Awaiting contributor log |
| Keshav | US-05 household aggregation | 2 pt / 5 h | AT05 split and reopen | Awaiting contributor log |
| Keshav | US-06 consecutive categories | 1 pt / 3 h | kWh and litres saved and reopened | Awaiting contributor log |
| **Forecast** | | **22 pt / 56 h** | Arnav 26 h, Keshav 30 h | No actual total yet |

## Definition of Done

Each issue needs a linked change with peer review by the other active team
member, the planned acceptance result and relevant regression results, and
updated documentation. Applicable keyboard/locale checks must pass and no
critical or high-severity defect may remain for the item. Close the issue
and burn its points only after the gate passes, recording the date and proof.

On 4 December the report records a pre-sprint engineering checkpoint.
Build and synthetic verification are evidence in the issue gates. Actual
sprint-day observations, teammate sign-off and member hours are unrecorded.
At this checkpoint all 22 points remain planned. Supervision and approvals
from earlier increments do not transfer to this one.

| When | Remaining | Decision |
| --- | ---: | --- |
| 4 Dec 2026, before kickoff | 22 | Keep the separate-conversion scope and prioritise read-only review, compatibility and failure recovery before styling. |
| Sprint 2 day 1–10 | Unrecorded | Enter the date, remaining points, accepted issue and evidence at each observed check-in. Compare with 11 points on day 5. |

If a Must item is blocked at midpoint, defer US-06 before reducing a Must
acceptance check and use the four-hour reserve for the blocked dependency.
Escalate a further trade-off to the supervisor and update the forecast,
issue and burndown together. Engineering implemented the narrow consecutive
category path ahead of the sprint. This is a candidate for review.
