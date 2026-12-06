# Footprint Lens — COMP2300 Software Engineering Group Project

## Product

**Footprint Lens: Contextual Choice Coach** — An India-centric carbon footprint awareness and reduction desktop application built with Java 21 and JavaFX 23.

Footprint Lens helps Indian households understand their carbon footprint through transparent, region-specific emission data, constraint-aware coaching that respects non-discretionary lifestyle choices, and clear separation of household versus personal scope.

## Team

| Member | Role |
|--------|------|
| **Arnav Mishra** | Product Owner, Research Lead, Evaluation Design, Documentation |
| **Keshav Singhal** | Scrum Master, Engineering Lead, Architecture, Testing, Build |

## Deliverables

The first three folders hold the submitted reports. Each later increment has its
own folder for the report, LaTeX source, design notes and test evidence. The
links below open the latest reviewed report versions.

| Deliverable | Folder | Report | Status |
| --- | --- | --- | --- |
| D1 — Problem space | [Submitted D1](Submitted%20D1/) | [PDF](Submitted%20D1/COMP2300_Team1_AM_KS_HM.pdf) | Submitted |
| D2 — Conceptual design | [Submitted D2](Submitted%20D2/) | [PDF](Submitted%20D2/COMP2300_D2_Report.pdf) | Submitted |
| D3 — Evaluation plan, architecture and setup | [Submitted D3](Submitted%20D3/) · [Supporting material](docs/D3/) | [PDF](Submitted%20D3/COMP2300_D3.pdf) | Submitted |
| D4 — Increment 1 | [docs/D4](https://github.com/arnav2811/axiom/tree/6d2278c77e3a58c39bbb1344f6f0907b56d1c7ed/docs/D4) | [PDF](https://github.com/arnav2811/axiom/blob/6d2278c77e3a58c39bbb1344f6f0907b56d1c7ed/docs/D4/COMP2300_D4.pdf) | Baseline on `main`. Updated report in [draft #14](https://github.com/arnav2811/axiom/pull/14) |
| D5 — Increment 2 | [docs/D5](https://github.com/arnav2811/axiom/tree/6d2278c77e3a58c39bbb1344f6f0907b56d1c7ed/docs/D5) | [PDF](https://github.com/arnav2811/axiom/blob/6d2278c77e3a58c39bbb1344f6f0907b56d1c7ed/docs/D5/COMP2300_D5.pdf) | Implementation in [draft #11](https://github.com/arnav2811/axiom/pull/11). Updated report in draft #14 |
| D6 — Increment 3 | [docs/D6](https://github.com/arnav2811/axiom/tree/6d2278c77e3a58c39bbb1344f6f0907b56d1c7ed/docs/D6) | [PDF](https://github.com/arnav2811/axiom/blob/6d2278c77e3a58c39bbb1344f6f0907b56d1c7ed/docs/D6/COMP2300_D6.pdf) | Application candidate in [draft #12](https://github.com/arnav2811/axiom/pull/12). Updated report in draft #14 |
| D7 — Evaluation | [docs/D7](https://github.com/arnav2811/axiom/tree/781e466b362b92ec2e616c0c6ae310e8f6ac2475/docs/D7) | [Pre-session PDF](https://github.com/arnav2811/axiom/blob/781e466b362b92ec2e616c0c6ae310e8f6ac2475/docs/D7/COMP2300_D7_PreSession.pdf) | Materials and analysis plan in [draft #13](https://github.com/arnav2811/axiom/pull/13). In-person sessions and results pending |

### Application downloads

| Increment | Application ZIP |
| --- | --- |
| D4 | [Footprint_Lens_D4.zip](https://github.com/arnav2811/axiom/raw/fb56b2d4d56d5ced98f93639aef041205921e331/downloads/Footprint_Lens_D4.zip) |
| D5 | [Footprint_Lens_D5.zip](https://github.com/arnav2811/axiom/raw/fb56b2d4d56d5ced98f93639aef041205921e331/downloads/Footprint_Lens_D5.zip) |
| D6 | [Footprint_Lens_D6.zip](https://github.com/arnav2811/axiom/raw/fb56b2d4d56d5ced98f93639aef041205921e331/downloads/Footprint_Lens_D6.zip) |
| D6 Experience preview | [Footprint_Lens_D6_Experience.zip](https://github.com/arnav2811/axiom/raw/33abdfa6318b81f4426df8b66ee9694d8a9f67ad/downloads/Footprint_Lens_D6_Experience.zip) |

The [downloads folder](https://github.com/arnav2811/axiom/tree/fb56b2d4d56d5ced98f93639aef041205921e331/downloads)
lists each archive's source commit and checksum. Extract the full ZIP and use
its launcher with Java 21. The
[release verification guide](https://github.com/arnav2811/axiom/blob/6d2278c77e3a58c39bbb1344f6f0907b56d1c7ed/docs/release-verification.md)
lists the platform-specific steps. The current D7 study uses the original D6 ZIP.

The Experience preview adds guided keyboard navigation, larger text, high contrast,
and a browser companion for reviewing scoped exports. See the
[quick guide](https://github.com/arnav2811/axiom/blob/699562f5a46b40882d1f8dc90378290c99b2c4d2/docs/experience/README.md),
[D4–D7 trajectory](https://github.com/arnav2811/axiom/blob/699562f5a46b40882d1f8dc90378290c99b2c4d2/docs/experience/trajectory.md)
and [draft PR #15](https://github.com/arnav2811/axiom/pull/15).

## Repository

- **Working Repository:** [GitHub](https://github.com/arnav2811/axiom.git) (branch: `main`)
- **Assessed Repository:** [University of Southampton GitLab](https://git.soton.ac.uk/am31g25/comp2300carbon)

## Making your next commit

For work on an open deliverable, use the branch shown at the top of its draft
pull request. For new work based on the merged repository, start a branch
from `main`. In GitHub, sign in as `arnav2811`, select that branch, open the
file and choose the pencil icon, then **Commit changes**. To add the commit
to an existing draft pull request, commit to its source branch.

## Technology Stack

| Component | Technology |
|-----------|-----------|
| Language | Java 21 LTS |
| UI Framework | JavaFX 23 (OpenJFX 23.0.1) |
| Build | Apache Maven 3.9+ |
| Testing | JUnit Jupiter 5.11.4, JaCoCo 0.8.12 |
| Persistence | Local CSV (`~/.footprint-lens/records.csv`) |

## Project Structure

```
comp2300/
  Submitted D1/                   # Immutable D1 baseline
  Submitted D2/                   # Immutable D2 baseline
  Submitted D3/                   # Submitted D3 report
  New/application/                # Java/JavaFX application source
    src/main/java/in/carbon/
      core/                       # Pure domain logic (zero JavaFX deps)
      ui/                         # JavaFX presentation layer
    src/test/java/in/carbon/core/ # Test suite
    pom.xml                       # Maven build descriptor
  docs/
    D3/                           # Evaluation plan, architecture, project plan, setup
      evaluation-materials/       # 6 evaluation materials files
      council/                    # 6 council review files
    D4/                           # Sprint 1 review, architecture evolution
      council/                    # 6 council review files
    D5/                           # Sprint 2 review, boundary testing, Sprint 3 plan
      council/                    # 6 council review files
    D6/                           # Sprint 3 review, user guide, final architecture
      council/                    # 6 council review files
    D7/                           # Evaluation materials and report source
      evaluation-materials/       # Evaluation forms and task instructions
      council/                    # 6 council review files
    audit/                        # Repository audit documents
    assessment/                   # Rubric compliance matrix
    traceability/                 # D1→D7 traceability chain
    change-log/                   # Detailed change records
  simulated-and-reconstructed/    # Fictional meeting minutes, reflections, SWOT
  learning-outcomes/              # Learning outcome records (D3-D7)
  CHANGELOG.md                    # Master changelog (D3-D7)
  genai.txt                       # AI assistance disclosure (D3-D7)
```

## Running the Application

**Recommended (Maven):**
```bash
cd New/application
mvn clean javafx:run
```

**1-Click Launchers (from project root):**

| Script | Description |
|--------|-------------|
| `run-app.bat` / `run-app.ps1` | Launch latest version (tries Maven first, falls back to javac) |
| `run-d3-baseline.bat` / `.ps1` | Launch in D3 architectural baseline mode (`--d3`) |
| `run-d5.bat` / `.ps1` | Launch in D5 Increment 2 mode (`--d5`) |
| `run-d2.bat` / `.ps1` | Launch D2 low-fi HTML prototype |
| `run-tests.bat` / `.ps1` | Run all tests via Maven |

**From inside `New/application/`:**
- `run-app.bat` / `run-app.ps1` — direct launch
- `run-d3-baseline.bat` / `.ps1` — D3 mode
- `scripts/build.ps1` — build and verify

## Running Tests

```bash
cd New/application
mvn clean test
```

Or from project root:
```
run-tests.bat
```

## AI Assistance

This project uses AI assistance as disclosed in `genai.txt`. All AI-generated content is reviewed and confirmed by team members before inclusion.

## D3 Reproducible Build Verification
Run `mvn -B clean verify` inside `New/application/` under JDK 21 LTS.
