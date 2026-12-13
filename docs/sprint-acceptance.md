# D4–D6 sprint acceptance record

The archive rereuns and design reviews were completed before the scheduled
sprints. They establish an engineering baseline the team can review at
kickoff. The 5 December logs below refer to the original ZIPs. The 13 December
replacement packages share source `84bde46`. Their new engineering checks
are recorded for [D4](D4/evidence/winter-verification.txt),
[D5](D5/evidence/winter-verification.txt) and [D6](D6/evidence/winter-verification.txt).
The team acceptance criteria remain open.

| Increment and schedule | Dated engineering evidence | Team evidence status |
| --- | --- | --- |
| D4, 25 Jan–5 Feb 2027 | On 4 Dec 2026, commit 99ff5a6 gave priority to save-before-publish. Commit 6ba5863 exercised fallback. On 5 Dec, the exact archive passed the packaged core and keyboard checks. [Run](D4/evidence/packaged-rerun.txt) | The December tracker recorded T1.8 in Review. Its native launch and dated teammate review are still open. [Sprint 1](D4/sprint-1-review.md) |
| D5, 15–26 Feb 2027 | On 4 Dec 2026, commits 3ec1a25 and 18cedf8 separated draft estimates from saved data. The minimum-width finding led to 72e3530. On 5 Dec, the exact archive passed its packaged scenarios. [Run](D5/evidence/packaged-rerun.txt) | Acceptance decisions and actual hours remain to be observed. [Sprint 2](D5/sprint-2-review.md) |
| D6, 8–19 Mar 2027 | On 5 Dec 2026, code at c26ed47 kept the export scope and confirmation fully visible. Packaged scenario and keyboard checks reproduced the projection, grant, revoke and cancel paths. [Run](D6/evidence/packaged-rerun.txt) | Release review, actual hours and teammate acceptance remain open. [Sprint 3](D6/sprint-3-review.md) |

## Evidence at the actual checkpoints

At each observed checkpoint, retain the date, open points by story, scope
changes and their reason. Reconcile accepted points against the previous
remaining total. In the burndown, plot only those dated actuals and state
when a change added or removed scope. Preserve the forecast as the original
comparison. A December test does not create a future acceptance event.

Record each teammate's real work and actual hours where the deliverable
requires them. For acceptance, cite the issue and criteria, archive SHA-256,
actual pass or defect and dated teammate decision under the existing
Definition of Done. A planned owner and an engineering test have distinct
jobs in the record. Use the [laptop verification guide](release-verification.md)
to collect the platform evidence from the candidate itself.
