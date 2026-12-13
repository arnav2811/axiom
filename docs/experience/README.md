# Footprint Lens accessible experience

## Quick start

Open the 13 December D6 ZIP, extract it fully, and run `Run-D6.cmd` on
Windows or `sh Run-D6.sh` on macOS or Linux with Java 21. Add `--demo` at the
end of the same command for a disposable fictional dataset. In the demo,
open **Monthly review** for March 2027 under **Household**.

- **Guide** or **F1** opens the guide. In D5 and D6, choose a destination
  to start the task. Ctrl on Windows or Linux and Command on macOS work with
  **1** for the entry form, **2** for saved records and **3** for D6 review.
  D4 displays its own shortcuts in the guide.
- In D5 and D6, **Display** offers larger text and high contrast for the
  current session. Change languages from the same header. Draft data keeps
  its existing units and scope.
- In D6, **Monthly review** has month controls and shortcuts to records,
  comparison, measured own use, suggestions and export. Select a record
  before comparing. The own-use reading clears when the month, scope or
  selected record changes, or when you leave review.

## Review a report on another device

Open `companion/index.html` in a browser and explore the bundled fictional
example. If your browser restricts local pages, run
`python3 -m http.server 8080 --bind 127.0.0.1 --directory companion` from
the extracted folder and visit `http://127.0.0.1:8080/` on that machine.
For your own data, open **Review CSV export** in D6,
check the month and scope and save to a new file. Move only that file to the
intended device using a transfer method you control and select it in the
companion. The companion keeps the selected snapshot in the open tab.
**Clear review** clears the view without deleting the file.

Use the search and filters to find rows, and open a row's details to review
the source and boundary. Totals keep CO₂ and CO₂e separate. Costs include only
rows with a known cost, and records without an estimate are counted
separately. Record entry and editing, what-if comparisons, own-use consent
and CSV export are available in the desktop application.

Use the [D4–D7 trajectory](trajectory.md) to see how these changes map to each
increment and to the pre-session D7 candidate decision. See the
[desktop guide](evidence/desktop-guide.png), [large-text view](evidence/desktop-large-contrast.png)
and [browser layouts](evidence/companion-layouts.png) in the engineering run.

## Winter edition display and access checks

D5 and D6 support dark appearance and reduced motion in **Display**.
High contrast takes priority while it is selected. The guide offers a
first-record prompt when there are no visible entries. In D6, monthly
coverage counts records with estimates, including true zero values,
against all records in the selected month and scope.

For the browser checks, use the loopback server above, Node.js with
Playwright, and a Chromium installation. Set
`PLAYWRIGHT_CHROMIUM_EXECUTABLE` to the executable path if needed.
From the repository root run
`node docs/experience/evidence/check-accessible-names.cjs http://127.0.0.1:8080/`.
This checks the names, role queries, filter status and clear action on
the sample in a reduced-motion context. It cannot establish how a screen
reader speaks the result. On the target system check keyboard-only entry,
dialog return, spoken names and units, high contrast, errors and the
reading order after the layout changes. Record the OS, assistive technology,
version, exact ZIP and any barriers in the engineering notes.
