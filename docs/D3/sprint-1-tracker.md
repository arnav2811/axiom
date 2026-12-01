# D3 Sprint 1 backlog and review workflow

This is the Sprint 1 planning baseline from D3 PDF Rev 6.1, §4.3. The sprint goal is a runnable vertical slice that records a valid or descriptive activity, explains the estimate and protection, and preserves the record after reopening. The entries below are planned work. A completed task needs its own acceptance and review evidence.

| Task | Story | Owner | Points | Hours | Prerequisite and acceptance check |
| --- | --- | --- | ---: | ---: | --- |
| T1.1 Activity form | D3-US-01 | Keshav | 3 | 7 | Derive the unit from the category. Accept zero and reject blank, negative, nonnumeric or above-one-million quantities. |
| T1.2 Estimate view | D3-US-01 | Keshav | 3 | 7 | After T1.1, show the fixture’s expected numeric estimate or a clear unavailable state. |
| T1.3 Protected choice | D3-US-02, D3-US-09 | Arnav | 3 | 7 | Save the flag and test that it suppresses advice without changing the estimate. |
| T1.4 Factor evidence | D3-US-03, D3-US-04 | Arnav | 3 | 7 | Show source, year, geography, denominator, metric, status and boundary. |
| T1.5 Descriptive records | D3-US-07 | Arnav | 3 | 7 | After T1.2, save repair or reuse with an unavailable estimate and no credited saving. |
| T1.6 Local persistence | D3-US-12 | Keshav | 5 | 12 | Save and reload, reject duplicate IDs and demonstrate rollback on a simulated add failure. |
| T1.7 Boundary and access checks | D3-US-13 | Arnav | 3 | 7 | Run the boundary and policy checks, verify the critical path by keyboard and link results to the stories. |
| T1.8 Reproducible setup | Project setup | Keshav | 1 | 2 | Verify launch and clean build from GitLab and obtain a second teammate’s reproduction. |
| **Planned total** | | | **24** | **56** | 12 points and 28 hours per developer. |

The ten-day sprint assumes 80 gross person-hours, with 20 reserved for coordination, review, coursework disruption and defects. Estimated tasks use 56 of the 60 remaining hours. The ideal burndown starts at 24 points and decreases by 2.4 points per working day. Only work meeting the Definition of Done reduces the actual line. Record scope changes explicitly at the next check-in.

During Sprint 1, track cards in **To do**, **In progress**, **Review** and **Done**. Each card records its story, owner, estimate, dependency and acceptance check. Link the branch or commit and test result before moving it to Review. A teammate checks acceptance and records approval before the card moves to Done. At the midpoint, inspect blocked dependencies and remaining hours. Defer optional styling before cutting Must-Have acceptance checks. At sprint review, demo the accepted path and carry incomplete work forward explicitly.

The dated [clean build](evidence/d3-clean-build.txt), [GitLab checkout](evidence/d3-gitlab-verification.txt) and [desktop check](evidence/d3-desktop-verification.txt) support T1.8 from one Windows environment and account. Team-member pull and build evidence and formal review are open. This file records the planned workflow and backlog. Live GitLab issue-board activity has not been verified.
