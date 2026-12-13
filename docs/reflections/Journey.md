# D3 · What would count as proof?

The most revealing moment in the Week 12 minutes [2] is a small one. Arnav demonstrated the repository import. Keshav initially could not find the expected history. Both people were looking for evidence of the same work, yet the person who knew where to look had an advantage. A handover that depends on its author standing beside the reader is difficult to reproduce.

## From a polished prototype to a reviewable design

Arnav’s D2 reflection [1] describes an interactive prototype that had to be simplified for critique. At D3 the team shared version seven while the report was still developing. That gave Keshav a concrete version to compare against D1 and D2. The more important change was to specify what should happen when a journey breaks.

Consider the promise that a household can safely record electricity. A diagram in which a Save button writes directly to a file is easy to draw. It leaves a difficult question unanswered. If the disk refuses the write, what should appear in the history?

D3 placed a storage interface, `RecordStore`, between the working state and the CSV file. The extra interface costs another abstraction to maintain. In return, a test can substitute a store that refuses a write without changing the calculation rules. The design earns its place only if that failure affects something the user can see. D4 supplied the check.

## What the two laptops established

The submitted report [3] distinguishes Arnav’s Windows build on 1 December, Keshav’s macOS evidence and a separate repository build. Each has a different use. The laptops demonstrate team access to a working environment. The archived source identifies what a third person can try to reproduce. Neither proves that a later packaged application launched on both laptops.

**Next practice.** At handover, ask the other person to locate a requirement, identify the exact build and reproduce a result without hints. Record where the handover breaks. That failure is more informative than another screenshot taken by the author.

**Evidence.** [Submitted D3, sections 2, 3 and 5](https://git.soton.ac.uk/am31g25/comp2300carbon/-/blob/main/Submitted%20D3/COMP2300_D3.pdf), Week 11 and 12 minutes, and [the tracker snapshot](https://git.soton.ac.uk/am31g25/comp2300carbon/-/blob/main/docs/D3/evidence/d3-sprint-1-tracker.md).

# D4 · The moment a save becomes true

A household enters 120 kWh. The illustrative factor is 0.820 kg CO₂e per kWh. The expected preview is 98.40 kg CO₂e. This example is deliberately easy to calculate so a reviewer can concentrate on what the interface promises.

## The tempting shortcut

Adding the record to the visible list immediately would make Save feel responsive. If the write then failed, the interface would have to undo the list entry, reverse any totals and restore the draft. An interruption between those steps could leave a convincing but false success message.

The selected sequence is easier to reason about. Validate the draft, show its assumptions, attempt the write, then publish the saved state. If the write fails, preserve the draft and the earlier records. The trade-off is that the user waits for local storage before receiving confirmation.

## What changed under test

The packaged keyboard check exercised a blank quantity and verified that focus returned to the field without a write. A separate failure check blocked file replacement. The edited draft remained available and both earlier records stayed intact. Reopening the store checked that the application could reconstruct a confirmed record from disk.

This is where D3’s architecture paid off. The design separated a calculation from a durable change. The test observed both sides of that boundary. A test that asserted only the number 98.40 would have passed even if every saved record disappeared after restart.

## A second failure that arithmetic cannot detect

Earlier review found that a manually supplied factor could appear verified. A mathematically correct answer accompanied by an inaccurate source label makes a stronger claim than the evidence supports. D4 follows the factor’s stored status through preview, CSV and inspection. The same principle explains why a protected journey can retain an estimate while suppressing advice.

**Open question.** Can a person who encounters a failed save say which records are safe and how to retry? A reviewer should ask this before offering instructions.

**Evidence.** [D4 architecture](https://git.soton.ac.uk/am31g25/comp2300carbon/-/blob/main/docs/D4/architecture.md) and [keyboard, recovery and restart checks](https://git.soton.ac.uk/am31g25/comp2300carbon/-/blob/main/docs/D4/evidence/winter-verification.txt).

# D5 · What should survive a change?

The D4 rule was to preserve the draft after failure. Applying that rule indiscriminately to D5 would have introduced a different problem. A person repeating last month’s quantity might have a new tariff. Remembering everything would quietly import an old assumption into a new decision.

## One draft, three deliberate changes

**Change the tariff.** With 168 kWh and a factor of 0.650 kg CO₂ per kWh, the estimate is 109.20 kg CO₂. A tariff of INR 8 gives INR 1,344. Raising only the tariff to INR 10 should raise cost to INR 1,680 and leave emissions unchanged. This isolates the cause of a change. A single combined score would hide it.

**Change the language.** An English–Hindi–English switch should preserve the unfinished entry, including a Devanagari decimal, its scope and protection. Recreating the form from translated strings risks losing the user’s work. Keeping stable category identifiers and translating the labels allows the interface to change around the draft.

**Change the occasion.** Repeat entry starts a new decision. Matching the category and scope makes the previous quantity useful, while leaving out historical assumptions reduces the risk of a misleading estimate. The price is an extra decision for someone whose rates really did stay the same.

## Where the first design fell short

The compact window exposed narrow labels. A translated string can be correct in a resource file and still fail on screen. The adjustment to the label column was therefore checked at 780 × 670 with a populated draft. This changed the unit of review from an isolated translation to a person’s unfinished task.

The scripted repeat took two activations. That result establishes the action count under controlled conditions. A novice may spend longer finding the shortcut than completing the form. A timed participant attempt and a question about what the shortcut remembered would address that uncertainty.

**Next practice.** For each new shortcut, write down one value that must carry over, one that must be cleared and one that must be explained. Review those expectations before writing the success test.

**Evidence.** [D5 design decisions](https://git.soton.ac.uk/am31g25/comp2300carbon/-/blob/main/docs/D5/architecture.md) and [packaged bilingual and projection scenarios](https://git.soton.ac.uk/am31g25/comp2300carbon/-/blob/main/docs/D5/evidence/winter-verification.txt).

# D6 · When a beautiful total is misleading

The March example contains four household records. Three have estimates. The water entry records 120 litres without an applicable emissions factor. An attractive dashboard could give the largest number the most space and leave the missing record invisible.

![The packaged March review separates the two metrics and shows coverage beside them.](../D6/evidence/winter-month.png)

## Why the denominator matters

The summary keeps 134.61 kg CO₂ and 0.00 kg CO₂e separate. The zero is a known value. The water entry is unknown. Substituting zero for every missing factor would make both cases look identical. The count of 3 / 4 preserves the distinction. It describes records with estimates. It cannot establish that 75 percent of household emissions have been measured.

## A privacy decision with a visible consequence

Dividing communal use evenly would make a personal chart easy to populate. The household record contains no evidence of equal use. Instead, a person can choose to show a measured quantity temporarily. In the scripted example, revealing 40 kWh leaves the shared 168 kWh unchanged. Leaving the review clears the reading. Switching to an empty personal scope removes the household summary.

**Test of understanding.** Ask whose total is on screen, what the missing record means and whether the temporary reading changed anyone else’s share. Each answer tests a different claim.

**Evidence.** [Monthly scope, known zero and privacy checks](https://git.soton.ac.uk/am31g25/comp2300carbon/-/blob/main/docs/D6/evidence/winter-verification.txt).

# D6 · Who controls the interface?

The request for a higher design score raised a more useful question. Which parts of the experience should the person be able to change without altering the record? Language, text size, contrast and motion all belong to the view. None is a reason to rewrite household data.

![Dark appearance in a compact window. The fields retain visible labels and units.](../D6/evidence/winter-dark.png)

## Resolving competing preferences

Dark appearance can help in a dim room. High contrast serves a different need. Letting both colour schemes compete could leave a control unreadable. The application gives contrast priority while retaining the dark preference. Reduced motion skips the tab fade. Keyboard tests checked focus after closing a dialog, the display controls and the absence of unintended writes.

The engineering evidence has limits. Two GTK resize warnings appeared during the virtual display run. The layout assertions passed. Native Windows, macOS and spoken feedback still need direct checks on the intended devices.

## Why a viewer instead of automatic synchronisation?

A full mobile editor would need decisions about identity, conflict resolution and who can update a shared record. The browser companion reads a deliberately exported month and scope. This narrows access and permits offline review. The trade-off is a copy that can become stale. Clearing the viewer leaves that file on disk.

**Evidence.** [Browser checks](https://git.soton.ac.uk/am31g25/comp2300carbon/-/blob/main/docs/D6/evidence/winter-browser.txt) used a local server because managed Chromium blocked direct file opening. Emulated touch and accessible names establish specific properties, while independent use remains an open question.

# D7 · What the software cannot tell us

A scripted run can save a record and read back 98.40 kg CO₂e. A participant can do the same and still believe that figure is their personal share. Treating both events as proof of understanding would miss the central risk identified in D3.

## Keeping the evaluation fair after redesign

The monthly overview offers a shorter route to the household total. Requiring everyone to open the category breakdown would penalise a valid design improvement. The revised protocol accepts either route and records which one the participant took. The moderator asks whose total it is without supplying the answer.

A second concern is dependency. If the first task fails, later tasks may have no record to inspect. The prepared recovery fixture supplies exactly one correct household record. The first outcome stays recorded. The reset is logged, and later attempts are scored on their own actions. This prevents one missing prerequisite from masquerading as several independent usability failures.

## How a finding would change the product

Consider a hypothetical participant who locates the total unassisted, explains the source correctly, then divides it by three. The observer should retain the successful navigation and the attribution error. A favourable ease rating cannot cancel the misunderstanding. A reasonable first change would put the shared-ownership explanation beside the number. A retest would use a different fictional household and ask the same neutral question.

This is a decision rule for future evidence. No such participant observation has been collected. The seven rehearsed paths and eleven analysis checks support preparation only.

## What still has to happen

Run controlled, consented sessions with another COMP2300 group. Keep the desktop build fixed and preserve assistance, missing attempts and unexpected explanations. Compare independent completions with assisted attempts and inspect contradictory cases before ranking changes. With a small group, report counts and actual denominators. Avoid projecting a prevalence estimate onto the wider student population.

**Evidence.** [Technical rehearsal](https://git.soton.ac.uk/am31g25/comp2300carbon/-/blob/main/docs/D7/evidence/winter-readiness.txt), [analysis plan](https://git.soton.ac.uk/am31g25/comp2300carbon/-/blob/main/docs/D7/analysis-plan.md) and [lab procedure](https://git.soton.ac.uk/am31g25/comp2300carbon/-/blob/main/docs/D7/lab/README.md).

# What to carry into the next review

The same mistake appeared in different forms across the project. A finished screen looked like a settled design. A correct calculation looked like a saved record. A fast script looked like an easy task. Each became less convincing when someone asked what else could produce the same result.

## Change the order of the work

**Before building**, write a plausible wrong result beside the intended one. For the dashboard this was a missing factor rendered as a measured zero. For evaluation it was a participant who finds a number but attributes it to the wrong person.

**During implementation**, choose a check that distinguishes the two outcomes. Restart the application after a save. Keep the draft populated while changing language. Change scope after showing a private reading. These transitions reveal more than a screenshot of the preferred end state.

**At review**, ask the second person to explain the result without being guided through it. Keep engineering evidence separate from the team decision. An automated pass can be attached to an issue immediately. Acceptance, time worked and changes to the burndown must come from the actual sprint.

## A limitation of this development history

The winter packages [4] use a shared codebase with different launchers. That simplifies regression testing but means their contents cannot prove exactly what existed at each sprint date. Preserve a dated source revision, package digest, decision and reviewer note at each real review. This makes it possible to explain why the plan changed and what was actually accepted.

## References

[1] Arnav Mishra. 2026. Individual Reflective Report, D2. COMP2300, University of Southampton Delhi.

[2] Arnav Mishra and Keshav Singhal. 2026. COMP2300 Week 11 and Week 12 Meeting Minutes. University of Southampton Delhi.

[3] Arnav Mishra and Keshav Singhal. 2026. Footprint Lens: From Concept to Development Plan. COMP2300 Deliverable 3, University of Southampton Delhi.

[4] Footprint Lens project team. 2026. D4–D7 winter engineering records and pre-session protocol. Source revision 3f262d9, report revision 6cc4109. Linked evidence accompanies each chapter.
