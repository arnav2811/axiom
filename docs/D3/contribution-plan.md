# D3 Contribution Plan

**Deliverable:** D3 — Evaluation Plan, Architectural Design and Technical Setup  
**Team:** Arnav Mishra, Keshav Singhal

---

## Planned Contribution Targets

Each team member has at least **3 meaningful, distinct work packages** for D3. These are substantive, separately reviewable changes — not artificial commit padding.

### Arnav Mishra — Minimum 3 Meaningful Contributions

| # | Work Package | Description | Proposed Commit Message | Type |
|---|-------------|-------------|------------------------|------|
| A1 | **D3 Initialisation & Structure** | Create D3 directory structure, rubric evidence matrix, report outline, evaluation protocol skeleton, traceability document | `D3: initialise deliverable structure, rubric matrix, and traceability chain` | Documentation |
| A2 | **Evaluation Plan & Materials** | Write complete evaluation protocol (method justification, 5 tasks, success criteria, analysis plan) and all 6 evaluation materials (info sheet, consent, facilitator script, task cards, SUS/SEQ, observation sheet) | `D3: establish evaluation protocol, task scenarios, and data collection instruments` | Documentation |
| A3 | **Architecture Design & Integration** | Write architecture document with ADRs, use-case diagram, requirements traceability. Lead council review. Final report integration and quality review. | `D3: add architecture ADRs, use-case diagram, and final report integration` | Documentation + Review |

### Keshav Singhal — Minimum 3 Meaningful Contributions

| # | Work Package | Description | Proposed Commit Message | Type |
|---|-------------|-------------|------------------------|------|
| K1 | **Technical Architecture & UML** | Create class diagram, sequence diagram, state machine diagram. Document package structure and layer invariants. | `D3: add UML class, sequence, and state diagrams for clean architecture` | Documentation |
| K2 | **Project Plan & Sprint Backlog** | Write project plan with 3-sprint roadmap, Sprint 1 detailed backlog (8 tasks, story points, owners), burndown chart, DoR/DoD. | `D3: establish 3-sprint roadmap with Sprint 1 backlog and burndown` | Documentation |
| K3 | **Risk Register & Project Setup** | Create 10-risk register with scoring, mitigations, contingencies. Verify Maven build, test harness, run scripts. Document infrastructure evidence. | `D3: add comprehensive risk register and verify build infrastructure` | Documentation + Engineering |

---

## Shared Responsibilities

| Activity | Arnav | Keshav |
|----------|:-----:|:------:|
| Council review (reviewer role) | ✅ Research & editorial perspective | ✅ Engineering perspective |
| Cross-examination and deliberation | ✅ | ✅ |
| Final readiness verdict | ✅ | ✅ |
| GenAI disclosure update | ✅ | ✅ |
| GitLab handover preparation | ✅ Commands & checklist | ✅ Execute push & verify |

---

> These are **planned contribution targets**, not fake commits. A commit is made under a student's identity only when that student genuinely authors or materially edits the change and confirms it. AI assistance is disclosed in `genai.txt`.

---

*Authors: Arnav Mishra, Keshav Singhal*

### D3 Engineering & Architecture Verification (Keshav Singhal - @Soulandsigma)
- Formalised headless `in.carbon.core` / `in.carbon.ui` layer boundaries, `ADR-01` to `ADR-06`, and Sprint 1 vertical-slice tasks (`T1.1`, `T1.2`, `T1.3`, `T1.6`, `T1.8`).
