"""Start one isolated Footprint Lens session from the frozen D6 release ZIP."""

import argparse
import csv
from datetime import date
import hashlib
import os
from pathlib import Path
import platform
import subprocess
import tempfile
import zipfile


ARCHIVE_SHA256 = "1196588211f91897d668385af59c8c22050f565b368de58e9bc077e719529c21"
ROOT = "Footprint-Lens-D6/"


def seed(store, mode):
    with store.open("x", newline="", encoding="utf-8") as output:
        writer = csv.writer(output)
        writer.writerow(["FOOTPRINT-LENS", "2"])
        if mode == "recovery":
            writer.writerow([
                "A", "lab-t1-recovery", "ELECTRICITY", "120", "HOUSEHOLD", "false",
                date.today().isoformat(), "", "0.820", "kWh", "CO2E",
                "Footprint Lens D3 synthetic electricity fixture", "2026",
                "Bengaluru, India (fictional household)", "Purchased household electricity use only",
                "ILLUSTRATIVE", "",
            ])
        elif mode == "assumptions":
            writer.writerow([
                "A", "lab-t7-168", "ELECTRICITY", "168", "HOUSEHOLD", "false",
                "2027-03-04", "", "0.716", "kWh", "CO2", "D2 illustrative scenario",
                "2026", "Fictional household", "Purchased electricity", "ILLUSTRATIVE", "8",
            ])


def run(archive, mode):
    architecture = platform.machine().lower()
    system = platform.system()
    if architecture in {"amd64", "x86_64"}:
        lib = {"Linux": "linux", "Darwin": "mac", "Windows": "win"}.get(system)
    else:
        lib = "mac-aarch64" if (system, architecture) == ("Darwin", "arm64") else None
    if not lib:
        raise ValueError("D6 supports x64 Linux, Windows and macOS, plus Apple Silicon macOS.")
    java = "java.exe" if system == "Windows" else "java"
    java_home = os.environ.get("JAVA_HOME")
    executable = str(Path(java_home, "bin", java)) if java_home else java

    with archive.open("rb") as release, tempfile.TemporaryDirectory(prefix="footprint-d7-") as folder:
        digest = hashlib.sha256()
        for block in iter(lambda: release.read(1024 * 1024), b""):
            digest.update(block)
        if digest.hexdigest() != ARCHIVE_SHA256:
            raise ValueError("Archive hash differs from the frozen assessed D6 release.")
        release.seek(0)
        lab = Path(folder)
        with zipfile.ZipFile(release) as bundle:
            names = [ROOT + "footprint-lens-d6.jar"]
            names.extend(n for n in bundle.namelist() if n.startswith(ROOT + "lib/" + lib + "/") and n.endswith(".jar"))
            if len(names) != 4:
                raise ValueError("Expected the application JAR and three JavaFX modules.")
            for name in names:
                bundle.extract(name, lab)
        package = lab / ROOT
        store = lab / "records.csv"
        seed(store, mode)
        before = store.read_bytes()
        print(f"Mode {mode}; local date {date.today()}; ZIP SHA-256 {ARCHIVE_SHA256}.", flush=True)
        options = [
            executable, f"-Dfootprint.lens.store={store}", f"-Djavafx.cachedir={lab / 'javafx-cache'}",
            "--module-path", str(package / "lib" / lib), "--add-modules", "javafx.controls",
            "-cp", str(package / "footprint-lens-d6.jar"), "in.carbon.ui.D6Application",
        ]
        result = subprocess.run(options, cwd=lab)
        if mode == "assumptions":
            unchanged = store.is_file() and store.read_bytes() == before
            print("T7 saved CSV byte comparison: " + ("unchanged" if unchanged else "CHANGED"), flush=True)
            if not unchanged:
                return 1
        return result.returncode


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("archive", type=Path, help="Path to Footprint_Lens_D6.zip")
    parser.add_argument("mode", choices=["primary", "recovery", "preset", "assumptions"])
    args = parser.parse_args()
    try:
        return run(args.archive, args.mode)
    except (OSError, ValueError, zipfile.BadZipFile) as exc:
        parser.exit(2, f"Lab launch failed: {exc}\n")


if __name__ == "__main__":
    raise SystemExit(main())
