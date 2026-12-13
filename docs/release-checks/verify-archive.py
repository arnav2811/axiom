"""Run the bundled core and desktop checks against an exact D4, D5 or D6 archive."""

import argparse
from datetime import datetime
from hashlib import file_digest
import os
from pathlib import Path
import platform
import subprocess
import tempfile
import zipfile


RELEASES = {
    4: (
        "3f262d95712f60663495d7df84058a83244a3a09",
        "6fd99eafb3d2b76fa0e3eae2219ed02b7ebb250cff5552dc69425604fc76b1a5",
        "KeyboardAcceptance",
    ),
    5: (
        "3f262d95712f60663495d7df84058a83244a3a09",
        "310ee0ea2703a928191ffceb5a905d38d1a852844ec4d3749ec2aeafcdd296f7",
        "D5Scenarios",
    ),
    6: (
        "3f262d95712f60663495d7df84058a83244a3a09",
        "20313d7239c621e6b16419c07e8b44b7dead0023684070dd9828c0df0dbf9bf6",
        "D6Scenarios",
    ),
}

PLATFORMS = {
    ("Linux", "x86_64"): "linux",
    ("Windows", "amd64"): "win",
    ("Darwin", "x86_64"): "mac",
    ("Darwin", "arm64"): "mac-aarch64",
}


def tool(name):
    home = os.environ.get("JAVA_HOME")
    return str(Path(home) / "bin" / name) if home else name


def verify(increment, archive, output=None):
    revision, expected, probe = RELEASES[increment]
    host = (platform.system(), platform.machine().lower())
    target = PLATFORMS.get(host)
    if target is None:
        raise ValueError(f"Unsupported release platform: {host[0]} {host[1]}")

    with archive.open("rb") as source, tempfile.TemporaryDirectory(prefix="footprint-release-") as folder:
        digest = file_digest(source, "sha256").hexdigest()
        if digest != expected:
            raise ValueError(f"D{increment} archive SHA-256 mismatch: expected {expected}, got {digest}")
        source.seek(0)
        root = Path(folder)
        with zipfile.ZipFile(source) as bundle:
            if damaged := bundle.testzip():
                raise ValueError(f"ZIP entry failed its integrity check: {damaged}")
            # Extract only after verifying the known hand-in archive bytes.
            bundle.extractall(root)

        print(f"D{increment} archive verification · {datetime.now().astimezone().isoformat(timespec='seconds')}", flush=True)
        print(f"Source revision: {revision}", flush=True)
        print(f"Archive SHA-256: {digest}", flush=True)
        print(f"Host: {host[0]} {platform.release()}, {host[1]}; JavaFX classifier: {target}", flush=True)
        subprocess.run([tool("java"), "-version"], check=True, timeout=12)

        package = root / f"Footprint-Lens-D{increment}"
        runtime = package / "lib" / target
        if len(list(runtime.glob("javafx-*.jar"))) != 3:
            raise ValueError(f"Missing JavaFX modules for {target}")
        jar = package / f"footprint-lens-d{increment}.jar"
        tests = package / "source" / "src" / "test" / "java" / "in" / "carbon"
        classes = root / "classes"
        screenshots = output.resolve() if output else root / "screenshots"
        classes.mkdir()
        screenshots.mkdir(parents=True)

        modules = ["--module-path", str(runtime), "--add-modules", "javafx.controls"]
        subprocess.run([
            tool("javac"), "--release", "21", "-encoding", "UTF-8", *modules,
            "-cp", str(jar), "-d", str(classes),
            str(tests / "core" / "CoreSmoke.java"), str(tests / "ui" / f"{probe}.java"),
            str(tests / "ui" / "AccessibleDesktop.java"),
        ], check=True, timeout=60)
        print("PASS: compiled the shipped source probes against the packaged application and JavaFX.", flush=True)

        java = [
            tool("java"), *modules, f"-Djavafx.cachedir={root / 'javafx-cache'}",
            "-Dprism.order=sw", "-cp", os.pathsep.join((str(jar), str(classes))),
        ]
        environment = os.environ | {"XDG_CACHE_HOME": str(root / "cache")}
        subprocess.run([*java, "in.carbon.core.CoreSmoke"], cwd=root, env=environment, check=True, timeout=30)
        subprocess.run([*java, f"in.carbon.ui.{probe}", str(screenshots)], cwd=root, env=environment, check=True, timeout=120)
        if increment == 6:
            subprocess.run([*java, "in.carbon.ui.AccessibleDesktop", str(screenshots)],
                           cwd=root, env=environment, check=True, timeout=120)
        print(f"PASS: D{increment} packaged {probe} completed on an isolated synthetic store.", flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("increment", type=int, choices=RELEASES)
    parser.add_argument("archive", type=Path)
    parser.add_argument("--screenshots", type=Path, help="New directory to retain synthetic screenshots")
    args = parser.parse_args()
    try:
        verify(args.increment, args.archive, args.screenshots)
    except (OSError, ValueError, zipfile.BadZipFile, subprocess.SubprocessError) as error:
        parser.exit(1, f"Archive verification failed: {error}\n")


if __name__ == "__main__":
    main()
