# D6 release keyboard smoke

The probe passed on the frozen `Footprint_Lens_D6.zip` at source revision
`c26ed478d8697be0048e1c9db605fa506492f016`. The transcript includes the
verified archive hash and results at 1080 × 790 and 780 × 670.

| Check | Observable result |
| --- | --- |
| CR-05 | Tab and Right open Monthly review. Typing March 2027 shows four household records with the expected electricity and water totals. |
| CR-06 | Shift+Tab returns to the record list. Down selects the protected comparison guard and Up returns to the 168 kWh baseline. Space on Compare shows the 147 kWh alternative, the 15.04 kg CO₂ difference and INR 168.00. |
| CR-07 | Typing leaves own use hidden. Space on grant shows 40 kWh beside the communal 168 kWh. Space on revoke clears the private reading and input. |
| CR-08 | Space on export opens a preview for the selected month, scope and four records. Escape closes it. The export path remains absent and the source CSV remains byte-identical throughout the journey. |

The probe starts `D6Application` from the extracted release JAR with an
isolated copy of its synthetic fixture. JavaFX Robot supplies each key
input. Control lookups read state and focus. The viewport check verifies
that each reached review control’s centre is within the scroll viewport.
Coverage is the tested English workflow on Linux. Screen readers, native
file-picker traversal, the export save path and other operating systems need
separate keyboard checks. The [archive transcript](../archive-verification.txt)
covers launcher behaviour and the broader packaged scenarios.

## Reproduce

Use Linux x86-64 with Java 21, Xvfb, `xdpyinfo` and the standard ZIP/hash
tools. Run from the repository root.

```sh
bash docs/D6/evidence/keyboard-release/run.sh /path/to/Footprint_Lens_D6.zip
```

The runner checks the ZIP hash, extracts the JAR and bundled Linux JavaFX
into a temporary directory and creates an isolated Xvfb display at `:116`.
Set `D6_TEST_DISPLAY` to another unused display or `XVFB` to an alternative
Xvfb executable as needed. Each window size gets its own store and user
directory. The runner removes the extracted files and fixture when it exits.
