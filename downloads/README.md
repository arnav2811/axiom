# Footprint Lens application downloads

These are the exact application archives used for the packaged checks. Download
the ZIP for your increment, extract it fully, and open the extracted folder.
Use Java 21 on a graphical desktop. On Windows, run the matching `Run-D*.cmd`.
On macOS or Linux, run the matching `Run-D*.sh` with `sh`.

| Application ZIP | Tested source | SHA-256 |
| --- | --- | --- |
| [Footprint_Lens_D4.zip](./Footprint_Lens_D4.zip) | [6ba5863](https://github.com/arnav2811/axiom/commit/6ba5863afefb22f9f8e6797976b0d57a44683554) | `338bfcb2adc3779861831ebe7d3aa86f9f608d02ed08432b93750d39d9ae5836` |
| [Footprint_Lens_D5.zip](./Footprint_Lens_D5.zip) | [72e3530](https://github.com/arnav2811/axiom/commit/72e353069957aef4eb8f926a51594b886db83060) | `598dbd32261b4850366e5d2ccc0e2db01ce96cc587a287e97b46285927b45dfe` |
| [Footprint_Lens_D6.zip](./Footprint_Lens_D6.zip) | [c26ed47](https://github.com/arnav2811/axiom/commit/c26ed478d8697be0048e1c9db605fa506492f016) | `1196588211f91897d668385af59c8c22050f565b368de58e9bc077e719529c21` |

See the [verification guide](https://github.com/arnav2811/axiom/blob/6d2278c77e3a58c39bbb1344f6f0907b56d1c7ed/docs/release-verification.md)
for the platform steps and evidence. D7 uses this exact D6 ZIP.

The bundles include OpenJFX 23.0.1 under GPLv2 with the Classpath Exception.
The matching [upstream source and licences](./openjfx-23.0.1-source.tar.gz)
are available alongside them. This is the official [23.0.1 GA revision](https://github.com/openjdk/jfx23u/tree/807712d13e7120957003e94545ff4358d25e5f27).

## D6 Experience preview

[Footprint_Lens_D6_Experience.zip](./Footprint_Lens_D6_Experience.zip) includes
the enhanced JavaFX app and responsive browser companion. The [source revision](https://github.com/arnav2811/axiom/commit/bd1a910f84846d6edec9b323ea5833a3fa2be412)
was packaged and replayed with synthetic data. The ZIP digest is
`f24e33e00c3fe8f5596a48ae4bcaacb1d1b203341a374b34a592ac4ee68ed52d`.
Use `Run-D6.cmd` or `sh Run-D6.sh` for the desktop preview and
`companion/index.html` for the browser preview. The companion reads a selected
scoped CSV locally. D7's study protocol still identifies the earlier D6 ZIP.
