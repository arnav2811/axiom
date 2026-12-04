# D4 usability and accessibility evidence

The [submitted D1 research](../../Submitted%20D1/COMP2300_Team1_AM_KS_HM.pdf) motivates understandable figures, sensitivity to choices constrained by safety and shift work, and communal accounting without unsupported attribution. The [submitted D2 design](../../Submitted%20D2/COMP2300_D2_Report.pdf) defines five design principles and expects a logical tab order, visible focus, keyboard submission, identifiable controls and feedback that preserves the draft. The [submitted D3 plan](../../Submitted%20D3/COMP2300_D3.pdf), Table 23 and Appendix D, turns those expectations into first-increment acceptance checks. The scope here is the D4 record-to-inspect journey. The high-fidelity evaluation with recruited participants belongs to D7.

## Critical-path checks

| ID | D2 principle and D3 scope | Reproducible check | Expected evidence |
| --- | --- | --- | --- |
| UX01 | DP3, T1.1/T1.7, AT01 | Open Log Activity with the keyboard. Traverse forwards and backwards, select a category and enter a blank, malformed, negative or above-limit quantity. Correct it without restarting the form. | Tab and Shift+Tab reach the enabled controls in a useful order. Visible focus is retained. Field-specific feedback explains recovery without discarding valid values. Zero and 1,000,000 are accepted, and the unit follows the category. |
| UX02 | DP1, T1.2/T1.4, AT02 | Enter a synthetic electricity record of 120 kWh. Inspect the configured `0.820 kg CO₂e/kWh` illustrative fixture. Separately inspect a user-supplied factor. | The fixture displays 98.40 kg CO₂e with the illustrative status. A supplied factor is labelled user supplied. Source, year, geography, denominator, metric, boundary and calculation can be found without relying on colour. |
| UX03 | DP2, T1.3, AT03 | Select a protected record and attempt to open a recommendation or a comparison. Compare the numeric result with an otherwise identical unprotected record. | The estimate is unchanged. A readable explanation identifies protection, and the optional advice/comparison path is disabled or guarded. |
| UX04 | DP4/DP5, T1.5/T1.6 | Record a repair or reuse event and restart with the same isolated store. Inspect the repair and compare the personal and household scopes. | The descriptive quantity is retained with an explicit unavailable estimate. No avoided-emissions credit appears. Household figures stay communal and separate from personal totals. |
| UX05 | DP3, T1.6, AT04 | Simulate a failed save on an isolated store, correct the storage problem, then retry. | The interface retains the draft and gives an actionable message. The previous records stay intact. One accepted retry creates one saved record. |
| UX06 | DP3, T1.7 | Repeat the critical path at default and minimum supported window sizes. Check a saved record, tab navigation, custom-factor fields, and feedback using Tab, Shift+Tab, Enter and Space where appropriate. | Controls and their text remain readable or reachable through scrolling. Focus is visible after actions. Labels identify inputs and a record can be distinguished through text, without icons or colour. |

## What to retain as evidence

Record the revision, launch command, operating system, Java and JavaFX versions, window size and use of a disposable data store. Keep the terminal output or harness result with the individual check IDs and capture the focused form, the factor inspector and the protected or descriptive result when shown. Log the observed outcome and known limitations for each check in the [D4 rubric evidence plan](rubric-evidence-matrix.md) or its linked test record. Use fictional records only.

At the initial review, the outcomes above are acceptance expectations. Static review of the inherited UI identified that the inspector labelled every populated factor as CEA-verified, although the form also allowed user-supplied factors. It also identified graphic-only record rows, a modal validation path without field focus, and a filter that rebuilt the focused button. These are implementation findings rather than findings from participant observation.

| Initial contrast sample | Inherited text and background | Calculated ratio |
| --- | --- | --- |
| Empty-state description | `#94A3B8` on white | 2.56:1 |
| Unavailable-estimate badge | `#64748B` on `#F1F5F9` | 4.34:1 |
| D4 subtitle at the light end of the header gradient | `#A7F3D0` on `#047857` | 4.28:1 |

These ratios use the source colours and the sRGB relative-luminance calculation, with 4.5:1 as the normal-text benchmark. Measure the delivered colours separately, then inspect focus and readability with the application running. A JavaFX smoke test supports the checked keyboard path and visible outcomes. Screen-reader behaviour, wider assistive-technology compatibility and WCAG conformance require their own evaluation.

## Observed on 4 December 2026

The [keyboard transcript](evidence/keyboard-acceptance.txt) records the
display-backed run on Linux using Xvfb. It shows separate blank and nonnumeric
recovery, forward and reverse traversal, preview and edit without a write,
exact synthetic and user-supplied results, protection, failed-save retention,
a successful retry, descriptive repair and a fresh-instance reopen.

The [minimum-viewport result](evidence/minimum-viewport.txt) records a separate
780 × 670 geometry check. Refresh remained above the status bar. The entry and
custom-factor controls fit horizontally, and vertical scrolling reached the
preview. The confirmation label was also checked in the display-backed run.

| Delivered contrast sample | Text on background | Ratio |
| --- | --- | --- |
| Empty-state description | `#475569` on `#FFFFFF` | 7.58:1 |
| Unavailable-estimate badge | `#475569` on `#F1F5F9` | 6.92:1 |
| D4 subtitle at the light end of the gradient | `#DCFCE7` on `#047857` | 4.99:1 |
| Inactive D4 tab | `#475569` on `#E2E8F0` | 6.15:1 |

The run covers synthetic input and the observed Linux viewport. Participant
usability, screen-reader behaviour, display scaling and other operating
systems remain outside its scope.
