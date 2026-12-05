#!/bin/sh
# Flow tests of track-spacer's row box with Bitwig's real widget classes (read only, no UI, nothing is changed):
# LayoutProbe (gap heights, live), PaintProbe (which rectangles get painted in which colour) and
# ArrangerListProbe (effect tracks and the master track sit in the same list and use the same row classes).
#
#   sh tools/probe-layout.sh
set -eu
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OUT="$ROOT/build/track-spacer-probe"
JDK="${JDK:-/opt/homebrew/opt/openjdk@25}"
BW="/Applications/Bitwig Studio.app/Contents"
case "$(uname -m)" in
  arm64) JAVA="$BW/PlugIns/JavaVM-arm64.bundle/Contents/Home/bin/java" ;;
  *)     JAVA="$BW/PlugIns/JavaVM-x64.bundle/Contents/Home/bin/java" ;;
esac
rm -rf "$OUT"; mkdir -p "$OUT"
BITWIG_JAR="$(sh "$ROOT/tools/probe-jar.sh")" # 6.1.7 names, also with a newer Bitwig installed
"$JDK/bin/javac" --release 21 -d "$OUT" "$ROOT/track-spacer/probe/LayoutProbe.java"
"$JAVA" -cp "$OUT:$BITWIG_JAR:$BW/Java/libs.jar" LayoutProbe
# PaintProbe is compiled against bitwig.jar (default package, Bitwig 6.1.7 names).
"$JDK/bin/javac" --release 21 -cp "$BITWIG_JAR:$BW/Java/libs.jar" -d "$OUT" "$ROOT/track-spacer/probe/PaintProbe.java"
"$JAVA" -cp "$OUT:$BITWIG_JAR:$BW/Java/libs.jar" PaintProbe
# ArrangerListProbe only reads bitwig.jar's bytecode (effect tracks + master in the arranger list); needs JDK 24+.
"$JDK/bin/javac" -d "$OUT" "$ROOT/track-spacer/probe/ArrangerListProbe.java"
"$JDK/bin/java" -cp "$OUT" ArrangerListProbe "$BITWIG_JAR"
