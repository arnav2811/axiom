# Verify the COMP2300 releases on Windows and macOS

Run these checks on each laptop and record what actually happens. The existing evidence covers Linux. The checks below use fictional records and the packaged launchers. [D4 Linux record](D4/evidence/archive-verification.txt) · [D5 Linux record](D5/evidence/archive-verification.txt) · [D6 Linux record](D6/evidence/archive-verification.txt)

## Identify the archive

From the ZIP's directory, run `Get-FileHash -Algorithm SHA256 .\Footprint_Lens_D4.zip` on Windows PowerShell or `shasum -a 256 Footprint_Lens_D4.zip` on macOS. Substitute the D5 and D6 filenames. Compare the printed hash before extracting each archive.

| Archive | Expected SHA-256 |
| --- | --- |
| `Footprint_Lens_D4.zip` | `338bfcb2adc3779861831ebe7d3aa86f9f608d02ed08432b93750d39d9ae5836` |
| `Footprint_Lens_D5.zip` | `598dbd32261b4850366e5d2ccc0e2db01ce96cc587a287e97b46285927b45dfe` |
| `Footprint_Lens_D6.zip` | `1196588211f91897d668385af59c8c22050f565b368de58e9bc077e719529c21` |

Extract the ZIP in full and open a terminal inside its `Footprint-Lens-D4`, `Footprint-Lens-D5` or `Footprint-Lens-D6` folder. The desktop launchers use Java 21 and the bundled JavaFX modules. Their Java executable comes from `JAVA_HOME` if it is set, otherwise from `PATH`. Use an x64 JVM on x64 Windows, and a JVM that matches `uname -m` on the Mac. Maven and an internet connection are unnecessary for the packaged run.

## Launch with fictional data only

Use PowerShell on Windows x64 to record the OS, architecture and JVM.

```powershell
Get-CimInstance Win32_OperatingSystem | Select-Object Caption, Version, OSArchitecture
$env:PROCESSOR_ARCHITECTURE
if ($env:JAVA_HOME) { & "$env:JAVA_HOME\bin\java.exe" -version } else { java -version }
```

For D4 or D5, use the matching extracted folder and set `$increment` to `4` or `5`. The second launch reopens the same temporary CSV so you can check persistence.

```powershell
$increment = 4
$testStore = Join-Path ([IO.Path]::GetTempPath()) "footprint-d$increment-$([guid]::NewGuid()).csv"
$previousJavaOptions = $env:JAVA_TOOL_OPTIONS
try {
    $env:JAVA_TOOL_OPTIONS = '-Dfootprint.lens.store="{0}"' -f $testStore
    & ".\Run-D$increment.cmd"
    & ".\Run-D$increment.cmd"
} finally {
    $env:JAVA_TOOL_OPTIONS = $previousJavaOptions
}
```

For D6, run `.\Run-D6.cmd --demo` in PowerShell. The window title identifies the synthetic demo.

Use Terminal on Intel or Apple Silicon macOS to record the OS, architecture and JVM.

```sh
sw_vers
uname -m
if [ -n "${JAVA_HOME:-}" ]; then "$JAVA_HOME/bin/java" -version; else java -version; fi
```

For D4 or D5 set `increment` to `4` or `5` in the matching extracted folder. Close the app normally between launches.

```sh
increment=4
test_dir=$(mktemp -d "${TMPDIR:-/tmp}/footprint-release.XXXXXXXX")
JAVA_TOOL_OPTIONS="-Dfootprint.lens.store=\"$test_dir/records.csv\"" sh "Run-D${increment}.sh"
JAVA_TOOL_OPTIONS="-Dfootprint.lens.store=\"$test_dir/records.csv\"" sh "Run-D${increment}.sh"
```

For D6, run `sh Run-D6.sh --demo` and use the copied fictional dataset. Save any test export to a new file in a separate temporary folder. Treat the D6 demo and each D4/D5 temporary store as independent runs.

## Check the visible results

### D4 · Record, protect and reopen

1. In **Log activity**, leave **Quantity** blank and try **Preview activity**. Expect a message and focus back on Quantity. No record should appear. Try Tab, Shift+Tab, and Space on a focused control.
2. Enter **120 kWh** for **Home electricity**, choose **Household** and **Illustrative electricity fixture**, and turn on **Protect this choice from suggestions**. Expect **98.40 kg CO₂e** and illustrative provenance. Try **Edit draft** and confirm the amount is retained. Preview again and **Save** once.
3. Select that record and open **Action guidance**. **Check guidance** should explain that protection suppresses suggestions. Log one **Repair or reuse** item and confirm **Estimate unavailable**. After the second launch, verify both records and the preserved household/protection and factor details. [D4 keyboard evidence](D4/evidence/keyboard-acceptance.txt)

### D5 · Live assumptions, language and repeat entry

1. In **Log activity**, enter a household electricity draft of **168 kWh**. Choose **Enter my own factor** and enter **0.650**, **CO₂**, source `Scenario T7 fictional fixture`, year `2026`, place `Fictional region` and boundary `Household electricity use`. Enter an electricity rate of **INR 8/kWh**. Expect **109.20 kg CO₂** and **INR 1,344.00**. At **INR 10/kWh**, expect **INR 1,680.00** and the same emissions.
2. Open **Review activity** and choose **Back to draft**. Check that the draft remains and that **Saved records** is still empty. Toggle **हिन्दी** and back to **English**, then check the quantity, scope and assumptions before saving the record.
3. With category and scope set, disconnect the network and use **Repeat last entry** then **Save**. Count those two primary actions and time from the first activation to save. The preset carries the quantity without a factor or tariff. Enter and save **120 litres** of water. Expect **eight modelled 15 L buckets** and **Unavailable** emissions. After the second launch, verify the kWh and litres records in **Saved records**. [D5 scenario evidence](D5/evidence/desktop-scenarios.txt)

### D6 · Review, compare and export

1. In **Monthly review**, enter `2027-03` and select **Household**. Expect four records in that month and scope, separate CO₂ and CO₂e totals, and water shown as unavailable for emissions. **My entries this session** should be empty on a fresh demo.
2. Select the **168 kWh** household electricity record. Set **Alternative quantity** to **147** and use **Compare quantities**. The app reports baseline minus alternative. Expect a difference of **21 kWh**, **15.04 kg CO₂** and **INR 168.00**, with the same saved assumptions. Select a protected or factorless record and check that comparison is unavailable. On the eligible baseline, **Defer** the optional suggestion and check that the decision stays visible for the session.
3. On the **168 kWh** record, type a fictional **40 kWh** and choose **Show my own use**. Expect the personal value alongside the unchanged communal amount. **Hide my own use** clears the reading. Check also that leaving and returning to the tab clears a newly shown reading.
4. Under the March household scope, open **Review CSV export** and check the four-record count. Set a new destination, press **Cancel** or Esc, and confirm no file exists there. Repeat with **Save**. The CSV should contain four data rows, with units and provenance, and omit February, personal entries, notes and the temporary own-use value. [D6 user guide](D6/user-guide.md) · [D6 scenario evidence](D6/evidence/desktop-scenarios.txt)

## Keep a short evidence record

Record each run using these fields. Keep screenshots and logs tied to the same ZIP and check. A failed or skipped check should include the actual message or reason.

| Evidence field | What to record |
| --- | --- |
| Operator and environment | Actual teammate, date and time with time zone, OS/version, processor architecture and Java version. |
| Artifact and launch | ZIP name, SHA-256, exact packaged launch command and exit or error output. Record offline status if checked. |
| Scenario outcome | D4–D6 step, actual result, and pass, fail or skipped. Include a fresh launch result for persistence or an export row count where tested. |
| Proof | One readable screenshot per increment with the relevant synthetic result, plus the terminal output for the archive hash, Java version and launch. A screenshot supports the state shown. |

Use only the temporary fixture stores and export paths. Hide shell usernames, home paths, unrelated windows and tokens before sharing proof. Keep participant or household data out of this verification. Report laptop executions as engineering checks and record any separately completed teammate review in its own evidence. D7 participation and outcomes are recorded through its approved study process.

If you also verify a source build, run `mvn -B clean verify` from an extracted archive's `source` directory with JDK 21 and Maven. Keep its command and actual exit status with the build transcript, separately from the packaged-launch check.

## Replay the archived source checks

For a second check on the same desktop, use Python 3.11+ and JDK 21. From
the repository root, point the runner to the ZIP already hashed above.
Substitute the increment and path.

```sh
python3 docs/release-checks/verify-archive.py 4 /path/to/Footprint_Lens_D4.zip
```

Under Windows PowerShell, use `py -3` and a native ZIP path. The runner
checks the fixed archive hash, compiles the shipped smoke sources against
the archived application JAR and opens the scenario on your display. It
uses temporary data and exits with a failure status when a check fails.
Its output verifies those scripted checks on the logged host. The manual
steps above separately verify the packaged startup and teammate interaction.
