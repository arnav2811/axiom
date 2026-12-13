#!/usr/bin/env python3
"""Bundle a Footprint Lens increment, source and platform JavaFX libraries."""

import argparse
import hashlib
import shutil
import tempfile
import urllib.request
import xml.etree.ElementTree as ET
import zipfile
from pathlib import Path


APP = Path(__file__).resolve().parents[1]
PROJECT = APP.parents[1]
PLATFORMS = ("linux", "win", "mac", "mac-aarch64")
MODULES = ("javafx-base", "javafx-graphics", "javafx-controls")
CENTRAL = "https://repo.maven.apache.org/maven2/org/openjfx"

UNIX_RUNNER = """#!/bin/sh
set -eu
cd "$(dirname "$0")"
case "$(uname -s):$(uname -m)" in
  Linux:x86_64) platform=linux ;;
  Darwin:x86_64) platform=mac ;;
  Darwin:arm64) platform=mac-aarch64 ;;
  *) echo "This archive supports Linux x64 and Intel or Apple Silicon macOS." >&2; exit 2 ;;
esac
java_exec=java
if [ -n "${JAVA_HOME:-}" ]; then java_exec="$JAVA_HOME/bin/java"; fi
exec "$java_exec" --module-path "lib/$platform" --add-modules javafx.controls \\
  @OPTIONS@-cp @JAR@ @MAIN@ "$@"
"""

WINDOWS_RUNNER = """@echo off
setlocal
cd /d "%~dp0"
if /I not "%PROCESSOR_ARCHITECTURE%"=="AMD64" (
  echo This archive requires an x64 Windows Java installation.
  exit /b 2
)
set "JAVA_EXE=java"
if defined JAVA_HOME set "JAVA_EXE=%JAVA_HOME%\\bin\\java.exe"
"%JAVA_EXE%" --module-path "lib\\win" --add-modules javafx.controls @OPTIONS@-cp @JAR@ @MAIN@ %*
exit /b %errorlevel%
"""

README_D4 = """Footprint Lens — COMP2300 D4 Increment 1

Use Java 21 or later with a graphical desktop. The archive includes the
application JAR and JavaFX 23 runtime libraries for x64 Windows, x64 Linux
and Intel or Apple Silicon macOS. Maven and internet access are not required
to run it. Linux also requires the normal JavaFX system dependencies (GTK
and a display server).

1. Extract this ZIP before running it.
2. Windows: run Run-D4.cmd. Linux or macOS: run sh Run-D4.sh.
3. Add a record from the activity form. For the fictional electricity
   example, enter 120 kWh and select the illustrative fixture. The exact
   estimate is 98.40 kg CO2e. Choose Household to preserve shared scope,
   and mark it protected to check that optional advice is withheld.
4. Use the preview to return to the draft or confirm the record. Reopen the
   app to inspect persisted records. Repair/reuse retains quantity with no
   unsupported numerical saving.

Records are kept locally in ~/.footprint-lens/records.csv unless
footprint.lens.store is explicitly set in the Java system properties.
Run on a disposable profile when checking sample data.

Source and pom.xml are under source/. To rebuild, run mvn -B clean verify
from source/ with a Java 21 JDK and access to the Maven dependencies.
The packaged launchers restrict the product to the D4 increment.
"""


README_D5 = """Footprint Lens — COMP2300 D5 Increment 2

Use Java 21 or later with a graphical desktop. The archive includes the
application JAR and JavaFX libraries for Linux x64, Windows x64 and Intel or
Apple Silicon macOS. Linux needs GTK and a display server. Launch requires
no Maven or network connection.

1. Extract the ZIP, then run Run-D5.cmd on Windows or sh Run-D5.sh on
   Linux and macOS.
2. Choose Home electricity and Household. Enter 168 kWh. Enter a user factor
   of 0.650 kg CO2/kWh with the fictional place, source, year and boundary
   stated in the report. Enter an example electricity rate of INR 8/kWh.
   The readouts show 109.20 kg CO2 and INR 1344.00 before saving.
3. Try INR 10/kWh, then Back to draft from review. Change language from the
   header and check the same draft. Review and Save to keep the record.
4. Use Repeat last entry and Save for a two-activation offline repeat in the
   selected category and scope. The proposal carries quantity only. New
   assumptions can be entered through the normal form.
5. Record 120 litres of water. The model displays eight 15 L buckets and an
   unavailable emissions estimate. Saved records retain both category units.

D5 uses ~/.footprint-lens/d5-records.csv by default. To check existing D4
data, copy that CSV first and set the footprint.lens.store Java property
to the copy. A D5 record with a tariff uses the version 2 CSV format.

Source and pom.xml are under source/. Run mvn -B clean verify there on
Java 21 to rebuild. A first build needs the standard Maven dependencies.
"""


README_D6 = """Footprint Lens — COMP2300 D6 Increment 3

Extract this ZIP. With Java 21 and a graphical desktop, run Run-D6.cmd
on x64 Windows or sh Run-D6.sh on x64 Linux or Intel/Apple Silicon macOS.
The required JavaFX modules are included. Linux also needs GTK.

The application keeps data on this device. See User-Guide.md for the
recording, review, consent and export paths. For a disposable synthetic
demo, run Run-D6.cmd --demo or sh Run-D6.sh --demo. Select Monthly review
then enter 2027-03 to reproduce the worked comparison.

Source and pom.xml are under source/. Run mvn -B clean verify there on
Java 21 to rebuild. A first build needs the standard Maven dependencies.
"""

EXPERIENCE_D6 = """
Guide and browser companion

Use Guide (F1) for shortcuts and Display for larger text or high
contrast. Monthly review has month controls and links to each review step.
Open companion/index.html in a browser to review the fictional example or
an explicitly exported D6 audit CSV on that device. The companion reads
the chosen file inside the browser tab.

Keep real exports private. Close the tab after use on a shared device.
"""


def launcher(template, increment, jar_name):
    options = "-Dfootprint.lens.d4-only=true " if increment == 4 else ""
    main_class = {4: "FootprintLensApp", 5: "D5Application", 6: "D6Application"}[increment]
    return (template.replace("@OPTIONS@", options)
            .replace("@JAR@", jar_name)
            .replace("@MAIN@", f"in.carbon.ui.{main_class}"))


def artifact(directory, module, version, platform):
    filename = f"{module}-{version}-{platform}.jar"
    remote = f"{CENTRAL}/{module}/{version}/{filename}"
    directory.mkdir(parents=True, exist_ok=True)
    with urllib.request.urlopen(remote + ".sha1", timeout=30) as response:
        expected = response.read().decode("ascii").split()[0].lower()
    path = directory / filename
    if not path.is_file() or hashlib.sha1(path.read_bytes()).hexdigest() != expected:
        with urllib.request.urlopen(remote, timeout=45) as response:
            data = response.read()
        if hashlib.sha1(data).hexdigest() != expected:
            raise ValueError(f"Artifact checksum does not match Maven Central: {filename}")
        path.write_bytes(data)
    return path


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--increment", type=int, choices=(4, 5, 6), default=4)
    parser.add_argument("--jar", required=True, type=Path, help="JAR produced by mvn clean verify")
    parser.add_argument("--output", required=True, type=Path)
    parser.add_argument("--cache", required=True, type=Path, help="JavaFX artifact download cache")
    parser.add_argument("--experience", action="store_true", help="Include the D6 browser companion")
    args = parser.parse_args()
    if args.experience and args.increment != 6:
        parser.error("--experience requires --increment 6")
    if not zipfile.is_zipfile(args.jar):
        parser.error("--jar must be a built application JAR")

    version = ET.parse(APP / "pom.xml").findtext(
        "m:properties/m:javafx.version", namespaces={"m": "http://maven.apache.org/POM/4.0.0"})
    if not version:
        parser.error("pom.xml must define javafx.version")

    args.output.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=args.output.parent) as temporary:
        bundle = Path(temporary) / "bundle.zip"
        with zipfile.ZipFile(bundle, "w", compression=zipfile.ZIP_DEFLATED) as archive:
            increment = args.increment
            prefix = f"Footprint-Lens-D{increment}/"
            jar_name = f"footprint-lens-d{increment}.jar"
            readme = {4: README_D4, 5: README_D5, 6: README_D6}[increment]
            readme += "\nF1 opens help. Use Ctrl (Command on Mac) with a number to switch views.\n"
            readme += ("1 Activities, 2 Log activity, 3 Guidance.\n" if increment == 4 else
                       "1 Log activity, 2 Saved records. Display adjusts text and contrast.\n")
            if args.experience:
                readme += EXPERIENCE_D6
                for name in ("index.html", "styles.css", "csv.js", "app.js"):
                    relative = Path("companion") / name
                    archive.write(APP / relative, prefix + relative.as_posix())
            archive.writestr(prefix + "README.txt", readme)
            if increment == 6:
                archive.write(PROJECT / "docs/D6/user-guide.md", prefix + "User-Guide.md")
            archive.writestr(prefix + f"Run-D{increment}.sh", launcher(UNIX_RUNNER, increment, jar_name))
            windows_runner = launcher(WINDOWS_RUNNER, increment, jar_name).replace("\n", "\r\n")
            archive.writestr(prefix + f"Run-D{increment}.cmd", windows_runner)
            archive.write(args.jar, prefix + jar_name)
            # Keep javafx:run aligned with the platform launcher for each edition.
            pom = (APP / "pom.xml").read_text(encoding="utf-8")
            main = launcher("@MAIN@", increment, jar_name)
            pom = pom.replace("in.carbon.ui.D6Application", main)
            if increment == 4:
                pom = pom.replace("</mainClass>", "</mainClass><options><option>"
                                  "-Dfootprint.lens.d4-only=true</option></options>")
            archive.writestr(prefix + "source/pom.xml", pom)
            for source in sorted((APP / "src").rglob("*")):
                if source.is_file():
                    archive.write(source, prefix + "source/" + source.relative_to(APP).as_posix())
            for platform in PLATFORMS:
                for module in MODULES:
                    path = artifact(args.cache, module, version, platform)
                    archive.write(path, f"{prefix}lib/{platform}/{path.name}")
        shutil.move(bundle, args.output)
    print(args.output)


if __name__ == "__main__":
    main()
