#!/bin/sh
# Layout test of master-strip's resizable volume section with Bitwig's real classes (read only, no UI).
# Needs JDK 25, runs on Bitwig's own Java.
#
#   sh tools/probe-master.sh
set -eu
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OUT="$ROOT/build/master-strip-probe"
JDK="${JDK:-/opt/homebrew/opt/openjdk@25}"
BW="/Applications/Bitwig Studio.app/Contents"
case "$(uname -m)" in
  arm64) JAVA="$BW/PlugIns/JavaVM-arm64.bundle/Contents/Home/bin/java" ;;
  *)     JAVA="$BW/PlugIns/JavaVM-x64.bundle/Contents/Home/bin/java" ;;
esac
rm -rf "$OUT"; mkdir -p "$OUT"
"$JDK/bin/javac" --release 25 -cp "$BW/Java/bitwig.jar:$BW/Java/libs.jar" -d "$OUT" "$ROOT/master-strip/probe/MasterProbe.java"
"$JAVA" -cp "$OUT:$BW/Java/bitwig.jar:$BW/Java/libs.jar" MasterProbe
