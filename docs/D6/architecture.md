# D6 release architecture

The D6 JavaFX entry point reuses the D5 record form and composes a release
review pane with the same Workspace and RecordStore boundary. D4 and D5
launchers retain their existing surfaces. Release data has a separate
default filename. The D6 reader preserves the earlier v1/v2 file format.

| Decision | Reason and alternative | Acceptance |
| --- | --- | --- |
| Derive the month review from saved records | Filter by calendar month and explicit scope. Group by the existing category IDs and exact CO₂/CO₂e metrics. Record unavailable counts separately from zero. A total cached or rounded per entry would hide omissions and introduce drift. | CR-05 calendar, empty, unavailable, zero and precision partitions. |
| Enforce comparison in the core | The alternative uses the same stored factor, metric and tariff, with a bounded quantity. A slider helps explore the local range and the field accepts an exact quantity. A comparison never replaces the recorded baseline. | CR-06 protected/factorless guards, two boundaries and the submitted D2 oracle. |
| Treat own-use consent as session-only | Grant requires a selected shared utility and a measured quantity supplied by the current user. Revoke, selection changes and leaving the view drop it. Earlier personal records have no owner identity, so the shared release does not show them. | CR-07 active session and reopen, 40 kWh beside unchanged communal 168 kWh. |
| Export a limited snapshot | Select one month and scope. Keep provenance, units and estimates while excluding notes, internal IDs and transient readings. Compare with direct overwrite and choose a new-file-only export with staged content. | CR-08 preview/cancel, attempted store/existing-file replacement, structured UTF-8 content and no network. |
| Keep one voluntary coaching outcome | Select one eligible item per month/scope from the visible records. Choose, Defer and Not feasible are distinct states. Protection wins and the decision changes neither the activity nor computed results. | AT08 outcomes, protected precedence, original bytes and reset on reopen. |

The own-use control changes presentation. It does not provide account
authentication or prevent someone with operating-system access reading CSV
files. Personal entries saved during a D6 session can be inspected in that
session. Earlier personal entries are retained in the local store but are
outside the D6 visible set. The audit export is scoped to visible records.
A newly exported file is independent of later changes to the app view.

## CR-07 consent transitions

The December engineering review found that D5's saved list could present earlier Personal rows in a shared view. A scope flag did not establish who had supplied those rows. D6 now feeds both the review and export from the same visible set. It contains household rows and the personal IDs added by the active session. Measured own use has a separate lifetime. [Review findings](2026-12-05-review.md) · [D5Application.visibleActivities](../../New/application/src/main/java/in/carbon/ui/D5Application.java)

```mermaid
stateDiagram-v2
    [*] --> Hidden
    Hidden --> Shown: Explicit grant with valid measured quantity
    Shown --> Shown: Valid replacement for selected utility
    Shown --> Hidden: Hide, refresh, change selection or leave tab
    Shown --> Hidden: Invalid replacement clears previous reading
    Hidden --> Hidden: Invalid request shows correction
```

The grant accepts only a selected household electricity or water record. The direct reading must lie between zero and the selected household quantity, inclusive, in its category's unit. A restart creates a fresh view with no reading. For the 168 kWh demo bill, the user can display 40 kWh and then hide it; both transitions leave the original 168 kWh record intact. [OwnDataView](../../New/application/src/main/java/in/carbon/core/OwnDataView.java) · [D6ReviewPane](../../New/application/src/main/java/in/carbon/ui/D6ReviewPane.java)

## CR-08 export sequence

```mermaid
sequenceDiagram
    actor User
    participant UI as D6ReviewPane
    participant Visible as D5Application.visibleActivities
    participant Export as AuditExport
    participant Files as Local filesystem
    User->>UI: Review CSV export
    UI->>Visible: Read visible saved records
    Visible-->>UI: Household and this session's personal records
    UI->>Export: prepare(visible, month, scope)
    Export-->>UI: Snapshot containing count, scope, month and CSV
    UI-->>User: Preview scope, month and count
    alt Cancel
        UI-->>User: Close preview
    else Save to an absolute CSV filename
        UI->>Export: writeNew(snapshot, destination, live store)
        alt Target exists or resolves to live store
            Export-->>UI: Refuse destination
        else New destination
            Export->>Files: Write UTF-8 temporary file beside destination
            Export->>Files: Publish by hard link or copy with CREATE_NEW
            Export->>Files: Clean up temporary file
            Export-->>UI: Return success or surface write failure
        end
    end
```

The local store can be absent before a first save. Its reserved path still needs protection. The exporter rejects existing names and links, and resolves the live store path before creating a staging file. Hard-link publication exposes the complete snapshot at once. The fallback streams to a newly created file and removes it if copying fails; a concurrent reader could see a partial fallback copy. The snapshot contains recorded parameters including metric, factor status, tariff and cost. Private notes, record IDs and the transient measured reading stay outside it. [AuditExport](../../New/application/src/main/java/in/carbon/core/AuditExport.java)

| Requirement | December engineering witness |
| --- | --- |
| CR-07 grant, invalid replacement and revocation | D6PrivacyTest exercises zero, valid and excessive readings, clears a previous grant on rejection, and keeps water in litres. D6Scenarios covers selection changes, tab exit and restarted personal visibility. |
| CR-08 authorised content | D6PrivacyTest checks that a March household snapshot excludes other scopes and months and distinguishes an available zero from unavailable emissions. D6Scenarios exports four March household rows through the preview. |
| CR-08 destination integrity | D6PrivacyTest compares source bytes, refuses existing and reserved paths including the absent live store, and checks staged-file cleanup after a successful export. The desktop scenario cancels with Escape and attempts to export to the source filename. |

[Privacy tests](../../New/application/src/test/java/in/carbon/core/D6PrivacyTest.java) · [Desktop scenario source](../../New/application/src/test/java/in/carbon/ui/D6Scenarios.java) · [Recorded desktop results](evidence/desktop-scenarios.txt)
