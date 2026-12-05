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
        "6ba5863afefb22f9f8e6797976b0d57a44683554",
        "338bfcb2adc3779861831ebe7d3aa86f9f608d02ed08432b93750d39d9ae5836",
        "KeyboardAcceptance",
    ),
    5: (
        "72e353069957aef4eb8f926a51594b886db83060",
        "598dbd32261b4850366e5d2ccc0e2db01ce96cc587a287e97b46285927b45dfe",
        "D5Scenarios",
    ),
    6: (
        "c26ed478d8697be0048e1c9db605fa506492f016",
        "1196588211f91897d668385af59c8c22050f565b368de58e9bc077e719529c21",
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


def verify(increment, archive):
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
        screenshots = root / "screenshots"
        classes.mkdir()
        screenshots.mkdir()

        modules = ["--module-path", str(runtime), "--add-modules", "javafx.controls"]
        subprocess.run([
            tool("javac"), "--release", "21", "-encoding", "UTF-8", *modules,
            "-cp", str(jar), "-d", str(classes),
            str(tests / "core" / "CoreSmoke.java"), str(tests / "ui" / f"{probe}.java"),
        ], check=True, timeout=60)
        print("PASS: compiled the shipped source probes against the packaged application and JavaFX.", flush=True)

        java = [
            tool("java"), *modules, f"-Djavafx.cachedir={root / 'javafx-cache'}",
            "-Dprism.order=sw", "-cp", os.pathsep.join((str(jar), str(classes))),
        ]
        environment = os.environ | {"XDG_CACHE_HOME": str(root / "cache")}
        subprocess.run([*java, "in.carbon.core.CoreSmoke"], cwd=root, env=environment, check=True, timeout=30)
        subprocess.run([*java, f"in.carbon.ui.{probe}", str(screenshots)], cwd=root, env=environment, check=True, timeout=120)
        print(f"PASS: D{increment} packaged {probe} completed on an isolated synthetic store.", flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("increment", type=int, choices=RELEASES)
    parser.add_argument("archive", type=Path)
    args = parser.parse_args()
    try:
        verify(args.increment, args.archive)
    except (OSError, ValueError, zipfile.BadZipFile, subprocess.SubprocessError) as error:
        parser.exit(1, f"Archive verification failed: {error}\n")


if __name__ == "__main__":
    main()
