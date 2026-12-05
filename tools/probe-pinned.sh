#!/bin/sh
# Flow test of pinned-tracks' building blocks with Bitwig's real classes (read only, no UI, nothing is changed):
# visibility rules on a comment stand-in, the pinned area's layout, the divider colour,
# and that every arranger column (aGj subclass) is one the mod handles.
# Needs JDK 25 (ClassFile API) and runs on Bitwig's own Java 25. Build the mod first (sh tools/build-mod.sh pinned-tracks).
#
#   sh tools/probe-pinned.sh
set -eu
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OUT="$ROOT/build/pinned-tracks-probe"
JDK="${JDK:-/opt/homebrew/opt/openjdk@25}"
BW="/Applications/Bitwig Studio.app/Contents"
case "$(uname -m)" in
  arm64) JAVA="$BW/PlugIns/JavaVM-arm64.bundle/Contents/Home/bin/java" ;;
  *)     JAVA="$BW/PlugIns/JavaVM-x64.bundle/Contents/Home/bin/java" ;;
esac
rm -rf "$OUT"; mkdir -p "$OUT"
BITWIG_JAR="$(sh "$ROOT/tools/probe-jar.sh")" # 6.1.7 names, also with a newer Bitwig installed
"$JDK/bin/javac" --release 25 -cp "$BITWIG_JAR:$BW/Java/libs.jar" -d "$OUT" "$ROOT/pinned-tracks/probe/PinProbe.java"
"$JAVA" -cp "$OUT:$BITWIG_JAR:$BW/Java/libs.jar" PinProbe "$BITWIG_JAR" "$ROOT/build/pinned-tracks/classes/bitwigmods/pinnedtracks/PinnedTracksHooks.class"
