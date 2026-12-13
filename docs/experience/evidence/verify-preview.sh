#!/usr/bin/env bash
# Rehearse the experience ZIP with fictional data on a graphical workstation.
set -euo pipefail
if [[ $# != 1 ]]; then
    echo 'Usage: bash docs/experience/evidence/verify-preview.sh <trusted experience ZIP>' >&2
    exit 2
fi
evidence=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd -P)
lab="$evidence/../../D7/lab"
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT

python3 -B - "$lab" "$work" "$1" <<'PY'
import hashlib
from pathlib import Path
import runpy
import sys
import zipfile

lab, work, archive = map(Path, sys.argv[1:])
with archive.open("rb") as release:
    digest = hashlib.sha256()
    for block in iter(lambda: release.read(1024 * 1024), b""):
        digest.update(block)
    print("Experience archive SHA-256:", digest.hexdigest())
    release.seek(0)
    with zipfile.ZipFile(release) as package:
        broken = package.testzip()
        if broken:
            raise SystemExit("Archive entry failed integrity check: " + broken)
        if "Footprint-Lens-D6/companion/index.html" not in package.namelist():
            raise SystemExit("Expected the D6 Experience ZIP")
        package.extractall(work)
fixtures = runpy.run_path(str(lab / "launch.py"))
for mode in ("primary", "recovery", "preset", "assumptions"):
    fixtures["seed"](work / (mode + ".csv"), mode)
PY

root="$work/Footprint-Lens-D6"
case "$(uname -s):$(uname -m)" in
    Linux:x86_64) modules="$root/lib/linux";;
    Darwin:x86_64) modules="$root/lib/mac";;
    Darwin:arm64) modules="$root/lib/mac-aarch64";;
    *) echo 'This verification runner supports Linux x64 and macOS.' >&2; exit 2;;
esac
jar="$root/footprint-lens-d6.jar"
sources="$root/source/src/test/java/in/carbon"
mkdir -p "$work/classes" "$work/cache"
export XDG_CACHE_HOME="$work/cache"
java="${JAVA_HOME:+$JAVA_HOME/bin/}java"
javac="${JAVA_HOME:+$JAVA_HOME/bin/}javac"
fx=(--module-path "$modules" --add-modules javafx.controls)
"$java" -version
"$javac" -encoding UTF-8 --release 21 "${fx[@]}" -cp "$jar" -d "$work/classes" \
    "$sources/core/CoreSmoke.java" "$sources/ui/AccessibleDesktop.java" "$sources/ui/D6Scenarios.java" \
    "$lab/EngineeringCheck.java"
run=("$java" "${fx[@]}" "-Djavafx.cachedir=$work/cache/javafx" -Dprism.order=sw -cp "$jar:$work/classes")
"${run[@]}" in.carbon.core.CoreSmoke
"${run[@]}" in.carbon.ui.AccessibleDesktop
"${run[@]}" in.carbon.ui.D6Scenarios "$work"
"${run[@]}" EngineeringCheck "$work/primary.csv" "$work/recovery.csv" "$work/preset.csv" "$work/assumptions.csv"
