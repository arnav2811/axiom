# D5 architecture delta

The Increment 2 launcher composes a separate `D5Application` using
`Workspace`, `RecordStore` and the shared Java-only domain. It retains the
constructor-wiring decision and the bilingual presentation seam from
Keshav's D3 design work. The D4 regression can launch the original view in
the same D5 codebase.

| Decision | Reason and rejected alternative | Evidence |
| --- | --- | --- |
| Treat context as an optional projection | An electricity tariff affects INR only. A 15 L bucket model affects water volume only. A combined footprint score would give these incompatible quantities an unjustified equivalence. | AT05/06 and T7 exact fixtures, plus the 120 L case. |
| Confirm an immutable record | Projection and preview build records without writing. A live save on every field change would make cancelling unsafe and persist malformed partial edits. | T7 checks cancellation against the exact original CSV bytes. |
| Write v2 only when a tariff exists | Adding a trailing versioned column keeps old quantities and factors visible. Recalculating a historical tariff from a new default would invent data. D4 and D5 use separate default data files. | Legacy and v1/v2 round trips, corrupt v2 rejection and D4 regression. |
| Reuse a compatible prior quantity | Derive the preset from the last persisted record for the current category and scope. A second preset database would duplicate state and encourage accidental reuse of historical assumptions. | Save two activations, leave the open draft intact, and store no old factor, tariff or note. |
| Localise stable control values | Switch the resource bundle in place while domain enums and the raw draft remain. Reconstructing the form on language changes would risk losing invalid or incomplete edits. | T6/AT07 and the display-backed English–Hindi round-trip. |
| Group by scope and metric | Each immutable activity carries one scope. A combined headline would obscure the household boundary and merge CO₂ with CO₂e. Totals include explicit numeric zero when calculated. Unavailable estimates contribute no numeric value. | AT05 checks both scopes, mixed metrics and exclusion of unknowns. |

## Record lifecycle

The entry form keeps raw draft text in its controls and computes live projections
from valid values. Editing an incomplete factor can leave the carbon estimate
unavailable while an exact cost is still visible. Review validates the draft and
creates a proposed activity with its own identifier. Only Save calls
`Workspace.add`, which publishes the new snapshot after the store succeeds.
Back to draft keeps the inputs available. Saved records remain available for
inspection, and the T7 check compares the exact pre-existing CSV bytes on cancel.

CR-06 what-if comparison, CR-07 own-data access and CR-08 export stay in
Sprint 3. No live real-world factor source or tariff has been asserted for
the T7 fixture. User-provided values retain their source and status.
