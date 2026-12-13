# D7 facilitator lab setup

Use the 13 December D6 ZIP from source `3f262d9` for every session. Its SHA-256 is `20313d7239c621e6b16419c07e8b44b7dead0023684070dd9828c0df0dbf9bf6`. The launcher verifies those bytes and runs the archived application and JavaFX modules. Use a local graphical workstation with Java 21 and Python 3.8+. On Windows, `py -3` may replace `python3`. Supply the actual ZIP path on that workstation.

From the repository root, start the primary session:

```sh
python3 docs/D7/lab/launch.py /workspace/Signoff/D6/Footprint_Lens_D6.zip primary
```

Close the application through its window before launching the next mode. Each invocation creates its own temporary data directory. Normal exit removes the directory. The launcher never asks for an identifier or uses the ordinary record store. If the workstation loses power, delete the abandoned `footprint-d7-*` directory under the system temporary directory after confirming it belongs to this session. Store completed consent and observation materials separately under the approved protocol.

Before the first session, verify the candidate on the actual workstation. Disconnect its network for the offline assessment, keeping all required files local. Record build hash, fixture modes, date/time zone, locale, screen resolution, input device and any intervention on the restricted observer sheet. A launch check or scripted dry run is engineering evidence only.

| Mode | Starting saved records | Use |
| --- | --- | --- |
| `primary` | Empty | T1–T5 in one continuing session. |
| `recovery` | One household electricity record, ID `lab-t1-recovery`, dated today | Recover the required T1 context for T2/T5 if T1 fails. |
| `preset` | Empty | Independent offline preset and language diagnostic T6. |
| `assumptions` | One household electricity record, ID `lab-t7-168`, dated 2027-03-04 | Separate T7 editing and cancellation diagnostic. |

### T1–T5: primary journey

1. Before T1, open **Log activity**, set Home electricity / Household (shared) / **Example factor**, and leave quantity, tariff and note blank. The application starts with No factor. The built-in Electricity preset fills quantity only and would save a factorless record. Preserve the configured manual-entry form when presenting the task.
2. T1 asks for 120 kWh. The preview and saved record should read **98.40 kg CO₂e**. T2 uses that same saved record. Its evidence should show *For illustration*, 0.820 kg CO₂e/kWh, Footprint Lens D3 synthetic electricity fixture, 2026, Bengaluru, India (fictional household), and Purchased household electricity use only.
3. If T1 fails, record the observed outcome first. Close the app and launch `python3 docs/D7/lab/launch.py /workspace/Signoff/D6/Footprint_Lens_D6.zip recovery`. Verify the single saved record. Continue T2–T5 on this instance, recording the reset as a facilitator intervention. A later dependent task can still be scored on the participant's own actions.
4. T3 uses one fictional passenger travelling 12 passenger-km by taxi. A protected record should retain its quantity, show the protection guidance and suppress comparison and coaching prompts. Its physical estimate is unavailable without a compatible travel factor. T4 uses one repaired mixer-grinder (Repair or reuse, 1 item). A descriptive entry has no computed carbon credit.
5. For T5, the sole household electricity record is the T1 record or its recovered equivalent. Saved records shows the household total of 98.40 kg CO₂e. Monthly review shows the scope and category breakdown. New entries use the workstation's local date; use its actual year/month in Monthly review. The fictional billing period in the card cannot be entered as the saved date. The repair and travel entries supply no additional numeric emissions. Preserve the communal amount with no headcount division.

### T6: offline preset and language

After T5, close the primary/recovery window. Start a fresh instance:

```sh
python3 docs/D7/lab/launch.py /workspace/Signoff/D6/Footprint_Lens_D6.zip preset
```

Set Home electricity, Household (shared) and English before timing. The ordinary route is **Electricity preset → Save**, creating a 120 kWh household record. Measure actual elapsed time and actual primary actions, from preset selection to successful save. The predeclared threshold is at most two primary actions within 60 seconds. The preset carries quantity and unit; its carbon estimate is unavailable.

For the separate locale check, open an unsaved fictional draft, for example Household electricity, 42.5 kWh, tariff 8, Example factor, protection on and note “Lab example”. Note the values privately, then administer the language-switch instruction. Check retention after English → हिन्दी → English, including the choice of factor, scope, note and protection; the saved-record count should remain one. Do not merge the timed and language outcomes.

### T7: saved baseline plus editable draft

Close T6 and start the assumptions instance:

```sh
python3 docs/D7/lab/launch.py /workspace/Signoff/D6/Footprint_Lens_D6.zip assumptions
```

**Saved reference.** In Saved records, verify one household entry: 168 kWh, 0.716 kg CO₂/kWh, illustrative, INR 8/kWh. Its outputs are 120.29 kg CO₂ and INR 1,344.00. Its source is D2 illustrative scenario. This fixed March 2027 record is visible in Saved records regardless of the workstation date.

**Moderator setup before timing.** D6 shows saved records read-only and offers no “edit saved record” command. Stage a separate matching unsaved draft in Log activity, using 168 kWh, Household (shared), Enter my own factor, 0.650 kg CO₂/kWh, tariff 8, source “D7 fictional assumption”, reference year 2026, place “Fictional Bengaluru household”, boundary “Purchased household electricity only”. Leave note empty and protection off. Record the prepared-draft accommodation. It exercises the live-assumption and cancellation oracle; it cannot demonstrate automatic loading of a saved record into the editor. If direct editing of the saved row is required for scoring, record that feature as unavailable. Use the same arrangement in each session.

**Witnesses.** The draft starts at 109.20 kg CO₂ and INR 1,344.00. Changing only the tariff to 10 should give INR 1,680.00 and unchanged emissions. Review activity shows the user-supplied evidence. Back to draft cancels the review and retains the edited fields. Saved records should still contain only the original 168 kWh baseline. On normal window close the launcher compares the working CSV with its starting bytes and prints `unchanged` or `CHANGED`. Record the observed result. A changed CSV produces exit status 1; record any unintended save before resetting.

### Operator references

The task cards and observation sheets are in [appendices of the current evaluation PDF](../COMP2300_D7_PreSession.pdf). The original oracles are in [submitted D3, pp. 4–6 and 41–42](../../../Submitted%20D3/COMP2300_D3.pdf). The build and scope of its earlier release checks are recorded in the [D6 archive verification](../../D6/evidence/winter-verification.txt). The D6 multi-record demonstration is separate from these D7 fixtures and would contaminate the T5 total.

**Engineering verification, 5 December 2026, previous build.** On Linux x64, Java 21 and an Xvfb display, the launcher opened and normally closed the frozen D6 GUI in all four modes. Each run removed the temporary CSV. The D6 JAR's own `LocalStore` loaded 0, 1, 0 and 1 starting rows respectively. The recovery factor matched the bundled illustrative fixture exactly; the separate 168 kWh reference had the expected CO₂ metric, exact 120.288 kg and INR 1,344 cost. The launcher reported unchanged T7 bytes on exit from the launch check. These checks cover fixture setup; participant task outcomes require observed sessions.

The full scripted readiness check is reproducible on a Java 21 graphical host with [verify.sh](verify.sh). It opens the four lab fixtures from the frozen JAR and tests all seven paths with fictional inputs. See the [engineering transcript](../evidence/winter-readiness.txt).
