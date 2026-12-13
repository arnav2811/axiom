# Footprint Lens application downloads

[Download the complete working collection](./COMP2300_Winter.zip) for the D4–D6 reports, apps, disclosures and D7 pre-session pack. Extract it and read START-HERE.txt first.

These are the exact application archives used for the packaged checks. Download
the ZIP for your increment, extract it fully, and open the extracted folder.
Use Java 21 on a graphical desktop. On Windows, run the matching `Run-D*.cmd`.
On macOS or Linux, run the matching `Run-D*.sh` with `sh`.

| Application ZIP | Tested source | SHA-256 |
| --- | --- | --- |
| [Footprint_Lens_D4.zip](./Footprint_Lens_D4.zip) | [84bde46](https://github.com/arnav2811/axiom/commit/84bde46ec390d9636eaf55556fdfe4809f634042) | `8a886d9cc4bf5523b2c3eedaaa4cc02811173303bb814d5a6beffbc2ef022e0b` |
| [Footprint_Lens_D5.zip](./Footprint_Lens_D5.zip) | [84bde46](https://github.com/arnav2811/axiom/commit/84bde46ec390d9636eaf55556fdfe4809f634042) | `ee36c8e2e1b6c1cd28116315cb14a734380e646c2be8bd1cbd2d536abbd35b32` |
| [Footprint_Lens_D6.zip](./Footprint_Lens_D6.zip) | [84bde46](https://github.com/arnav2811/axiom/commit/84bde46ec390d9636eaf55556fdfe4809f634042) | `2863974a687b7dcc41c5f5b4ef3f961d7374c7c683aaf50055ebf0c748c5c5df` |

See the [verification guide](https://github.com/arnav2811/axiom/blob/deliverable/d4-d7-accessible-experience/docs/release-verification.md)
for the platform steps and evidence. D7 uses this exact D6 ZIP.

The bundles include OpenJFX 23.0.1 under GPLv2 with the Classpath Exception.
The matching [upstream source and licences](./openjfx-23.0.1-source.tar.gz)
are available alongside them. This is the official [23.0.1 GA revision](https://github.com/openjdk/jfx23u/tree/807712d13e7120957003e94545ff4358d25e5f27).

## Archived preview, superseded on 13 December 2026

[Footprint_Lens_D6_Experience.zip](./Footprint_Lens_D6_Experience.zip) includes
the enhanced JavaFX app and responsive browser companion. The [source revision](https://github.com/arnav2811/axiom/commit/bd1a910f84846d6edec9b323ea5833a3fa2be412)
was packaged and replayed with synthetic data. The ZIP digest is
`f24e33e00c3fe8f5596a48ae4bcaacb1d1b203341a374b34a592ac4ee68ed52d`.
Use `Run-D6.cmd` or `sh Run-D6.sh` for the desktop preview and
`companion/index.html` for the browser preview. The companion reads a selected
scoped CSV locally. Use the current D6 ZIP above for the D7 protocol.
