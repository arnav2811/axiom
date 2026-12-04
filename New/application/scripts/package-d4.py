#!/usr/bin/env python3
"""Bundle the tested D4 application, source and platform JavaFX libraries."""

import argparse
import hashlib
import shutil
import tempfile
import urllib.request
import xml.etree.ElementTree as ET
import zipfile
from pathlib import Path


APP = Path(__file__).resolve().parents[1]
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
if [ -n "\${JAVA_HOME:-}" ]; then java_exec="$JAVA_HOME/bin/java"; fi
exec "$java_exec" --module-path "lib/$platform" --add-modules javafx.controls \\
  -Dfootprint.lens.d4-only=true -cp footprint-lens-d4.jar in.carbon.ui.FootprintLensApp "$@"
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
"%JAVA_EXE%" --module-path "lib\\win" --add-modules javafx.controls -Dfootprint.lens.d4-only=true -cp footprint-lens-d4.jar in.carbon.ui.FootprintLensApp %*
exit /b %errorlevel%
"""

README = """Footprint Lens — COMP2300 D4 Increment 1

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
    parser.add_argument("--jar", required=True, type=Path, help="JAR produced by mvn clean verify")
    parser.add_argument("--output", required=True, type=Path)
    parser.add_argument("--cache", required=True, type=Path, help="JavaFX artifact download cache")
    args = parser.parse_args()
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
            prefix = "Footprint-Lens-D4/"
            archive.writestr(prefix + "README.txt", README)
            archive.writestr(prefix + "Run-D4.sh", UNIX_RUNNER)
            archive.writestr(prefix + "Run-D4.cmd", WINDOWS_RUNNER.replace("\n", "\r\n"))
            archive.write(args.jar, prefix + "footprint-lens-d4.jar")
            archive.write(APP / "pom.xml", prefix + "source/pom.xml")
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
