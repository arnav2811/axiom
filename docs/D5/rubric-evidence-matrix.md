# D5 distinction evidence plan

Baseline recorded 4 December 2026 before Increment 2 changes. The submitted
D3 design and [D4 Sprint 2 plan](../D4/sprint-2-plan.md) govern the scope.
The first increment's 31-test and Linux desktop evidence is the regression
baseline. This plan records targets. Executed evidence is dated separately.

| D5 criterion | Deliverable and acceptance gate |
| --- | --- |
| Design | D4-to-D5 comparison, UML and review/commit sequence, documented alternatives, and attribution to the existing composition-root and localisation decisions. Separate context from emissions, keep core JavaFX-free and make review side-effect free. Preserve old activity data and the D4 entry path. |
| Application | Runnable Increment 2 ZIP. Demonstrate local presets, bilingual in-progress entry, independent tariff and factor projection, readable scoped totals and two categories saved and reopened. Each path has a clear unavailable state and protects existing data on cancellation. |
| Testing | Re-run D4 clean verification and desktop regression. Exercise D5 boundaries and equivalence partitions in JUnit. Reproduce D3 T6 and T7 on JavaFX with an isolated store, named expected results, fixtures, timing scope and retained evidence. |
| Planning | Keep the 22-point / 56-hour Sprint 2 forecast with a dated pre-sprint checkpoint. Include a burndown, a Definition of Done gate by item, separate estimated and actual hours per person, explained reprioritisation, and an owner/dependency/acceptance plan for Sprint 3. Mark future observations and teammate review as pending. |

| Sprint 2 item | Acceptance case |
| --- | --- |
| CR-01 | 168 kWh × INR 8/kWh gives INR 1,344.00 of variable electricity cost. 120 L ÷ 15 L/container gives 8 modelled containers. Quantities, costs and emissions remain separate and explicit when unavailable. |
| CR-02 | The T7 draft with a user-supplied 0.650 kg CO₂/kWh factor shows 109.20 kg CO₂. Tariff-only changes change cost only. Factor-only changes preserve tariff. Cancel leaves the previous record and CSV intact. |
| CR-03 | From an existing compatible local preset, two deliberate activations open review and confirm. Target ≤60 seconds after scope and language are set. No network or silent scope/protection overwrite. Record automated and human evidence separately. |
| CR-04 | English and Plain Hindi share stable category and field identifiers. Switching in either direction preserves quantity text, scope, protection, tariff, factor and note. Verify focus and recovery at the supported minimum size. |
| US-05 | Household estimates stay communal. Keep CO₂ and CO₂e separate and exclude unavailable estimates. Personal records remain outside the household total. |
| US-06 | Save two different category-owned units consecutively and reopen both records from disk. |
| Integration | Run the clean build, D4 regression and D5 scenarios at the released source revision. Team acceptance requires dated teammate review and linked issue evidence. |

D4 and D5 pre-sprint builds may be recorded as engineering evidence. They
do not supply later sprint burndown points, team hours, or human sign-off.

## Evidence checkpoint, 4 December 2026

| Area | Executed evidence | Open evidence |
| --- | --- | --- |
| Design | [Architecture delta](architecture.md) and [council review](2026-12-04-review.md) | Incorporate formal feedback when available. |
| Application | [T6 and T7 desktop checks](evidence/desktop-scenarios.txt), isolated [archive launch](evidence/archive-verification.txt) and [Hindi viewport](evidence/03-hindi-draft.png) | Verify the current archive on Windows and macOS and gather teammate acceptance. |
| Testing | [49 passing JUnit tests](evidence/build-verification.txt), [D4 desktop regression](evidence/d4-regression.txt), [D5 desktop scenarios](evidence/desktop-scenarios.txt) and [network trace](evidence/scenario-network.txt) | Display-backed checks use synthetic inputs. Human and screen-reader testing are separate. |
| Planning | [Pre-sprint record, Definition of Done and task-hours plan](sprint-2-review.md) and [Sprint 3 forecast](sprint-3-plan.md) | Record dated in-sprint points, actual member hours and per-issue approval. |

## Exact archive replay, 5 December 2026

The frozen ZIP passed its bundled core and desktop scenarios against the
extracted application JAR on Linux. [Packaged rerun](evidence/packaged-rerun.txt).

The accessibility follow-up extends CR-04 with bilingual guidance,
view settings and a reflowing entry layout. Replay draft preservation
and the CR-03 two-action route on the updated candidate.
[D5 follow-up and acceptance gates](../experience/trajectory.md#d5--use-a-familiar-language-and-a-comfortable-view)

## Release check on 13 December 2026

[Packaged checks](evidence/winter-verification.txt) use the D5 launcher scope
and the shared [Java 21 build](../experience/evidence/winter-build.txt) at
`84bde46`. Earlier archive checks describe the earlier builds. Engineering
checks do not close the planned sprint or count towards accepted points.
