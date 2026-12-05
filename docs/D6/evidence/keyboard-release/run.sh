#!/usr/bin/env bash
set -euo pipefail

if [[ $# != 1 ]]; then
  echo 'Usage: bash run.sh /path/to/Footprint_Lens_D6.zip' >&2
  exit 2
fi

archive=$(realpath -- "$1")
here=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd -P)
expected=1196588211f91897d668385af59c8c22050f565b368de58e9bc077e719529c21
actual=$(sha256sum -- "$archive")
if [[ ${actual%% *} != "$expected" ]]; then
  echo 'This check requires the verified D6 release archive.' >&2
  exit 2
fi
if [[ $(uname -sm) != 'Linux x86_64' ]]; then
  echo 'This runner uses the archive’s Linux x86-64 JavaFX modules and Xvfb.' >&2
  exit 2
fi

scratch=$(mktemp -d)
display_pid=''
cleanup() {
  if [[ -n $display_pid ]]; then
    kill "$display_pid" 2>/dev/null || true
    wait "$display_pid" 2>/dev/null || true
  fi
  rm -rf -- "$scratch"
}
trap cleanup EXIT

export DISPLAY=${D6_TEST_DISPLAY:-:116}
export XDG_CACHE_HOME="$scratch/cache"
if xdpyinfo >/dev/null 2>&1; then
  echo "Choose an unused private display with D6_TEST_DISPLAY ($DISPLAY is already active)." >&2
  exit 2
fi
"${XVFB:-Xvfb}" "$DISPLAY" -screen 0 1400x1000x24 -nolisten tcp -ac > "$scratch/xvfb.log" 2>&1 &
display_pid=$!
display_ready=false
for poll in {1..40}; do
  if xdpyinfo >/dev/null 2>&1; then
    display_ready=true
    break
  fi
  if ! kill -0 "$display_pid" 2>/dev/null; then break; fi
  sleep .1
done
if [[ $display_ready != true ]]; then
  cat "$scratch/xvfb.log" >&2
  exit 2
fi

unzip -q "$archive" 'Footprint-Lens-D6/footprint-lens-d6.jar' 'Footprint-Lens-D6/lib/linux/*.jar' -d "$scratch"
release="$scratch/Footprint-Lens-D6"
mkdir -p "$scratch/classes"
java_dir=${JAVA_HOME:+$JAVA_HOME/bin/}
"${java_dir}javac" --module-path "$release/lib/linux" --add-modules javafx.controls \
  -cp "$release/footprint-lens-d6.jar" -d "$scratch/classes" "$here/D6KeyboardRelease.java"

printf 'Archive SHA-256: %s\n' "${actual%% *}"
printf 'System: %s, Xvfb %s\n' "$(uname -sm)" "$DISPLAY"
TZ=Asia/Kolkata date '+Run: %Y-%m-%d %H:%M:%S %Z'
"${java_dir}java" -version 2>&1
for minimum_window in false true; do
  trial="$scratch/window-$minimum_window"
  mkdir -p "$trial/home"
  "${java_dir}java" --module-path "$release/lib/linux" --add-modules javafx.controls \
    -Duser.home="$trial/home" -Djavafx.cachedir="$scratch/cache/javafx" -Dprism.order=sw \
    -Dfootprint.lens.keyboard.min-window="$minimum_window" \
    -cp "$scratch/classes:$release/footprint-lens-d6.jar" D6KeyboardRelease "$trial/records.csv"
done
