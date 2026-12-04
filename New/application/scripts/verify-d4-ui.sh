#!/usr/bin/env bash
# Exercise the D4 application on a dedicated graphical test display.
set -euo pipefail

if [[ $# -lt 1 ]]; then
  echo 'Usage: verify-d4-ui.sh <evidence directory> [additional Maven options]' >&2
  exit 2
fi

mkdir -p -- "$1"
evidence_directory=$(cd -- "$1" && pwd -P)
shift
application_directory=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)
runtime_cache=$(mktemp -d)
classpath_file="$runtime_cache/classpath"
trap 'rm -rf -- "$runtime_cache"' EXIT
cd -- "$application_directory"

"${MAVEN_CMD:-mvn}" -B -ntp "$@" test-compile dependency:build-classpath \
  -DincludeScope=test -Dmdep.outputFile="$classpath_file"
XDG_CACHE_HOME="$runtime_cache" "${JAVA_HOME:+$JAVA_HOME/bin/}java" \
  -Dprism.order=sw -Djavafx.cachedir="$runtime_cache/javafx" \
  -cp "target/test-classes:target/classes:$(cat <"$classpath_file")" \
  "${FOOTPRINT_LENS_UI_PROBE:-in.carbon.ui.KeyboardAcceptance}" "$evidence_directory"
