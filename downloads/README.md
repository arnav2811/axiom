# Footprint Lens application downloads

[Download the winter collection, second edition](./COMP2300_Winter.zip) for the D4–D6 reports, apps, disclosures and D7 pre-session pack. Extract it and read START-HERE.txt first.

These are the exact application archives used for the packaged checks. Download
the ZIP for your increment, extract it fully, and open the extracted folder.
Use Java 21 on a graphical desktop. On Windows, run the matching `Run-D*.cmd`.
On macOS or Linux, run the matching `Run-D*.sh` with `sh`.

| Application ZIP | Tested source | SHA-256 |
| --- | --- | --- |
| [Footprint_Lens_D4.zip](./Footprint_Lens_D4.zip) | [3f262d9](https://github.com/arnav2811/axiom/commit/3f262d95712f60663495d7df84058a83244a3a09) | `6fd99eafb3d2b76fa0e3eae2219ed02b7ebb250cff5552dc69425604fc76b1a5` |
| [Footprint_Lens_D5.zip](./Footprint_Lens_D5.zip) | [3f262d9](https://github.com/arnav2811/axiom/commit/3f262d95712f60663495d7df84058a83244a3a09) | `310ee0ea2703a928191ffceb5a905d38d1a852844ec4d3749ec2aeafcdd296f7` |
| [Footprint_Lens_D6.zip](./Footprint_Lens_D6.zip) | [3f262d9](https://github.com/arnav2811/axiom/commit/3f262d95712f60663495d7df84058a83244a3a09) | `20313d7239c621e6b16419c07e8b44b7dead0023684070dd9828c0df0dbf9bf6` |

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
