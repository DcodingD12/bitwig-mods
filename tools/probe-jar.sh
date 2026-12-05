#!/bin/sh
# Prints the path of the Bitwig jar the probes (tools/probe-*.sh) compile and run against. The probes use
# Bitwig 6.1.7 (macOS) names: with that version installed it is the installed jar; with a newer one it is a copy of
# the installed jar renamed back to 6.1.7 names (tools/view_jar.py, made in build/ when missing or outdated).
# The copy is Bitwig's code: it stays in build/ and is never shared or committed.
set -eu
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
SRC="macos-6.1.7"
BITWIG_JAVA_DIR="/Applications/Bitwig Studio.app/Contents/Java"
JAR="$BITWIG_JAVA_DIR/bitwig.jar"
NOW="macos-$(/usr/libexec/PlistBuddy -c 'Print CFBundleShortVersionString' "$BITWIG_JAVA_DIR/../Info.plist")"
if [ "$NOW" = "$SRC" ]; then echo "$JAR"; exit 0; fi

MAPS_BML="${MAPS_BML:-$HOME/Library/Application Support/PatchbayLauncher/installs/BML-0.36.0-dev.17-macos}"
OFFICIAL="$MAPS_BML/maps/$NOW-map1/remap/${SRC}__${NOW}.tsv.gz"
INVERSE="$ROOT/build/${NOW}__${SRC}.tsv.gz"
VIEW="$ROOT/build/bitwig-view-$SRC.jar"
[ -f "$OFFICIAL" ] || { echo "PROBE_ERROR: no remap $OFFICIAL (does this BML know Bitwig $NOW?)" >&2; exit 1; }
mkdir -p "$ROOT/build"
if [ ! -f "$INVERSE" ] || [ "$OFFICIAL" -nt "$INVERSE" ] || [ "$JAR" -nt "$INVERSE" ]; then
  python3 -I "$ROOT/tools/invert_remap.py" "$OFFICIAL" "$JAR" "$INVERSE" >&2
fi
if [ ! -f "$VIEW" ] || [ "$INVERSE" -nt "$VIEW" ] || [ "$ROOT/tools/view_jar.py" -nt "$VIEW" ]; then
  python3 -I "$ROOT/tools/view_jar.py" "$JAR" "$INVERSE" "$VIEW.tmp" >&2
  mv "$VIEW.tmp" "$VIEW"
fi
echo "$VIEW"
