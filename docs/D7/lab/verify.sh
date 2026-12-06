#!/usr/bin/env bash
# Engineering check only. This starts a local JavaFX window and uses fictional records.
set -euo pipefail
if [[ $# != 1 ]]; then
    echo 'Usage: bash docs/D7/lab/verify.sh <frozen D6 archive>' >&2
    exit 2
fi
lab=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd -P)
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT
python3 -B - "$lab" "$work" "$1" <<'PY'
import hashlib
from pathlib import Path
import runpy
import sys
import zipfile

lab, work, archive = map(Path, sys.argv[1:])
fixture = runpy.run_path(str(lab / "launch.py"))
with archive.open("rb") as release:
    digest = hashlib.sha256()
    for block in iter(lambda: release.read(1024 * 1024), b""):
        digest.update(block)
    if digest.hexdigest() != fixture["ARCHIVE_SHA256"]:
        raise SystemExit("Expected the frozen D6 archive")
    print("Frozen archive SHA-256:", digest.hexdigest())
    release.seek(0)
    with zipfile.ZipFile(release) as package:
        package.extractall(work)
for mode in ("primary", "recovery", "preset", "assumptions"):
    fixture["seed"](work / (mode + ".csv"), mode)
PY
root="$work/Footprint-Lens-D6"
case "$(uname -s):$(uname -m)" in
    Linux:x86_64) modules="$root/lib/linux";;
    Darwin:x86_64) modules="$root/lib/mac";;
    Darwin:arm64) modules="$root/lib/mac-aarch64";;
    *) echo 'This verification runner supports Linux x64 and macOS.' >&2; exit 2;;
esac
classes="$work/classes"
mkdir -p "$classes" "$work/cache"
export XDG_CACHE_HOME="$work/cache"
"${JAVA_HOME:+$JAVA_HOME/bin/}javac" --module-path "$modules" --add-modules javafx.controls \
    -cp "$root/footprint-lens-d6.jar" -d "$classes" "$lab/EngineeringCheck.java"
"${JAVA_HOME:+$JAVA_HOME/bin/}java" --module-path "$modules" --add-modules javafx.controls \
    "-Djavafx.cachedir=$work/cache/javafx" -Dprism.order=sw \
    -cp "$root/footprint-lens-d6.jar:$classes" EngineeringCheck \
    "$work/primary.csv" "$work/recovery.csv" "$work/preset.csv" "$work/assumptions.csv"
