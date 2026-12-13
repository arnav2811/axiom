# D6 rubric-to-evidence plan

Prepared on 4 December 2026 before implementing D6, against the brief and
the [D5 Sprint 3 forecast](../D5/sprint-3-plan.md). The tested regression
baseline is the D5 candidate at b6fbdef. D6 is the final increment.

| Rubric category | Evidence target | Acceptance gate |
| --- | --- | --- |
| Working Code | Cumulative JavaFX release with shared review, comparison, own data, export and optional coaching. A user guide describes the real controls and recovery. | Extract and launch the ZIP. Verify end-to-end workflows on synthetic data and keep D4/D5 entry, validation, accessibility and persistence regressions green. |
| Design and Planning | Updated design and consent states, decision rationale and scope changes, 23-point forecast, dated checkpoint, and per-person task/actual hours record. | Show protected/consent/record boundaries independently from the presentation. Forecast 8–19 March 2027, 54 estimated hours. Record actuals and human acceptance when observed. |
| Testing | Reproducible unit, boundary, integration, desktop, offline export, archive and historical regressions. | Named objective oracles, source revision, run output and meaningful negative cases. Separate engineering acceptance from participants and the team's Definition of Done. |
| User guide (required hand-in material) | Concise task-based guide in the report and available with the app. | Verify the controls, examples, data boundaries and error recovery against the packaged candidate. |

| D5 plan item | D6 acceptance target |
| --- | --- |
| CR-05 / D2-US08 | Month, category and selected scope are explicit. CO₂ and CO₂e stay distinct. Empty, missing and zero remain distinguishable. |
| CR-06 / D2-US06 | 168 to 147 kWh with the stored illustrative 0.716 kg CO₂/kWh and INR 8/kWh displays 120.29 vs 105.25 kg CO₂ and estimated differences of 15.04 kg CO₂ and INR 168. Protected or factorless baselines cannot be compared. No saved data changes. |
| CR-07 / D2-US07 | Shared data remains communal. Grant requires direct input for the selected shared utility record. Revoke, changing selection and restart clear session-only own-use projection. Never infer another resident's use or expose unowned historical personal records. |
| CR-08 / D2-US09 | Explicit selected month/scope and preview count. Export only authorised records, units, provenance, tariff and calculated results. Omit private notes and temporary own-use data. Cancel and failure preserve records and refuse source-file replacement. |
| US-08 / AT08 | At most one reasoned optional suggestion. Choose, Defer and Not feasible remain distinct session states, protection wins, and no savings are recorded. |
| Release and guide | Clean build, D4 and D5 regression, current D6 scenarios, archive launch and clear user/help boundaries. Store a testable fixture for later evaluation without claiming D7 observations. |

This release candidate can be verified before Sprint 3 starts. Sprint-day
progress, actual hours and teammate acceptance need dated human records.

## 5 December evidence checkpoint

| Area | Delivered evidence | Remaining observations |
| --- | --- | --- |
| Working Code | [Release scenarios](evidence/desktop-scenarios.txt) and [extracted ZIP](evidence/archive-verification.txt). | Windows and macOS launch and teammate acceptance. |
| Design and Planning | [Architecture](architecture.md), [council findings](2026-12-05-review.md), [task and hours table](sprint-3-review.md), and report forecast. | Actual in-sprint records, actual hours and dated human acceptance. |
| Testing | [73 JUnit tests](evidence/build-verification.txt), [D4 regression](evidence/d4-regression.txt), [D5 regression](evidence/d5-regression.txt), and [packaged end-to-end run](evidence/archive-verification.txt). | The executed run used Linux and synthetic data. |
| User guide | The [task-based guide](user-guide.md) is included in the report and archive. | Platform-specific experience and participant use remain outside the test scope. |

## Exact archive replay, 5 December 2026

The frozen ZIP passed its bundled core and desktop scenarios against the
extracted application JAR on Linux. [Packaged rerun](evidence/packaged-rerun.txt).
The separate [keyboard replay](evidence/keyboard-release/README.md) reached
comparison, own-use grant and revoke, and export cancellation at two window
sizes. The saved records stayed byte-identical.

The accessibility follow-up adds guided desktop review and a responsive
browser companion for opening an explicitly saved audit export. Keep
existing CR-05–CR-08 acceptance cases and test the companion separately
for reflow, keyboard reach, scope validation and data handling.
[D6 follow-up and acceptance gates](../experience/trajectory.md#d6--navigate-the-review-and-read-an-export-on-another-device)

## Release check on 13 December 2026

[Packaged checks](evidence/winter-verification.txt) use the D6 launcher scope
and the shared [Java 21 build](../experience/evidence/winter-build.txt) at
`84bde46`. Earlier archive checks describe the earlier builds. Engineering
checks do not close the planned sprint or count towards accepted points.
