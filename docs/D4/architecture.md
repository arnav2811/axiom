# D4 architecture delta

D4 keeps D3's Java 21 and JavaFX boundary, immutable records, exact decimal
arithmetic, deterministic policy, explicit composition and offline CSV. No
database, cloud call or framework dependency enters the runtime.

1. The presentation validates the draft and shows its preview before writing.
   Its readout uses the stored provenance. The D3 synthetic electricity
   fixture has an explicit illustrative status. A manual source keeps the
   user-supplied status. Without a factor, the record remains descriptive.
2. The workspace depends on `RecordStore`. The production adapter is
   `LocalStore`; tests can inject an adapter that fails on demand. A write
   saves the candidate collection before publishing it to the in-memory
   list. Failed deletion also preserves prior ordering and action decisions.
3. The CSV reader accepts both existing version-1 headers. It preserves
   quoted carriage returns and rejects duplicate IDs and provenance without a rate as I/O errors.
   After a failed load, the workspace blocks writes until a successful load.
4. The store temp file and target live under the same parent. Use atomic
   replacement where available, with the existing non-atomic fallback.
   Recovery assertions cover thrown I/O failures and parse errors. Broader
   multi-process locking and crash recovery are separate concerns.
5. Packaging locks the first-increment view while retaining later modes in
   the source tree. The package uses local JavaFX distributions rather than
   resolving Maven artifacts at launch.

## Dependencies

    JavaFX view → workspace → RecordStore ← LocalStore → versioned CSV
         ↓           ↓
    FactorCatalogue + CarbonService + ActionPlanner

The [D4 report](d4-report.tex) shows the dependency and save/retry diagrams.
For runnable checks see the evidence linked from the [rubric matrix](rubric-evidence-matrix.md).
