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
