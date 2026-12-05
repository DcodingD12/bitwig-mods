#!/bin/sh
# modkit finish when the installed Bitwig is NEWER than the names the source uses
# (build.json "translate_to"."installed", e.g. source in 6.1.7 names, Bitwig 6.1.10 installed).
# build-mod.sh calls it instead of the plain "modkit finish" in that case.
#
#   sh tools/finish-remapped.sh <mod-folder> <source names, e.g. macos-6.1.7> <installed, e.g. macos-6.1.10> [framework jars...]
#
# 1. A copy of the compiled classes is translated to the installed names (@Hook strings: tools/HookNames.java,
#    everything else: BML's helper remapper with the official remap <source>__<installed> of the map pack of
#    the BML in $MAPS_BML) and finished against the REAL installed jar: every hook target and call must exist there.
# 2. The hooks.json that finish wrote is translated back to the source names (inverse remap), and the classes
#    get the plain source names without the kit's annotations (what finish does to them), so translate-mod.sh
#    continues as before.
# Nothing is written outside build/.
set -eu

MOD_ID="${1:?usage: sh tools/finish-remapped.sh <mod-folder> <source names> <installed> [jars...]}"
SRC="${2:?source names missing}"
NOW="${3:?installed version missing}"
shift 3
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
WORK="$ROOT/build/$MOD_ID"
MAPS_BML="${MAPS_BML:-$HOME/Library/Application Support/PatchbayLauncher/installs/BML-0.36.0-dev.17-macos}"
BML="${BML:-/Applications/BML-0.36.0-dev.13-macos}"
JDK="${JDK:-/opt/homebrew/opt/openjdk@25}"
BITWIG_JAVA_DIR="/Applications/Bitwig Studio.app/Contents/Java"
case "$(uname -m)" in
  arm64) JAVA="/Applications/Bitwig Studio.app/Contents/PlugIns/JavaVM-arm64.bundle/Contents/Home/bin/java" ;;
  *)     JAVA="/Applications/Bitwig Studio.app/Contents/PlugIns/JavaVM-x64.bundle/Contents/Home/bin/java" ;;
esac
REMAPPER="$MAPS_BML/loader/tools/bitwig-helper-remapper.jar"
OFFICIAL="$MAPS_BML/maps/$NOW-map1/remap/${SRC}__${NOW}.tsv.gz"
INVERSE="$ROOT/build/${NOW}__${SRC}.tsv.gz"
[ -f "$OFFICIAL" ] || { echo "FINISH_ERROR: no remap $OFFICIAL (does this BML know Bitwig $NOW?)" >&2; exit 1; }
# Made once per remap (it only depends on BML's map and the installed jar).
if [ ! -f "$INVERSE" ] || [ "$OFFICIAL" -nt "$INVERSE" ] || [ "$BITWIG_JAVA_DIR/bitwig.jar" -nt "$INVERSE" ]; then
  BML="$BML" python3 -I "$ROOT/tools/invert_remap.py" "$OFFICIAL" "$BITWIG_JAVA_DIR/bitwig.jar" "$INVERSE"
fi

R="$WORK/remapped"
rm -rf "$R"; mkdir -p "$R/installed" "$R/hooknames" "$R/stripped"
"$JDK/bin/jar" --create --file "$R/compiled.jar" -C "$WORK/classes" .

remap() { # <in.jar> <out.jar> <remap.tsv.gz> <report>
  "$JDK/bin/java" -jar "$REMAPPER" "$1" "$2" "$3" "$R/none.tsv" "$4" "$MOD_ID" >/dev/null
  grep -q "^warnings=0$" "$4" || { echo "FINISH_ERROR: remapper warnings, see $4" >&2; exit 1; }
}

# 1. Check against the installed Bitwig.
"$JDK/bin/java" "$ROOT/tools/HookNames.java" translate "$WORK/classes" "$R/hooknames" "$OFFICIAL"
"$JDK/bin/jar" --create --file "$R/hooknames.jar" -C "$R/hooknames" .
python3 -I "$ROOT/tools/obf_remap.py" translate "$OFFICIAL" "$R/to-installed.tsv.gz"
remap "$R/hooknames.jar" "$R/installed.jar" "$R/to-installed.tsv.gz" "$R/report-installed.txt"
(cd "$R/installed" && "$JDK/bin/jar" xf ../installed.jar && rm -rf META-INF)
"$JAVA" -jar "$MAPS_BML/modkit/bml-modkit.jar" finish "$R/installed" "$R/hooks-installed.json" \
  "$BITWIG_JAVA_DIR/bitwig.jar" "$BITWIG_JAVA_DIR/libs.jar" "$@"

# 2. Back to the source names: the hooks (strict, with a round trip) ...
python3 -I "$ROOT/tools/translate_hooks.py" "$R/hooks-installed.json" "$INVERSE" "$WORK/hooks.json" >/dev/null
python3 -I "$ROOT/tools/translate_hooks.py" "$WORK/hooks.json" "$OFFICIAL" "$R/hooks-again.json" >/dev/null
python3 -c 'import json,sys; sys.exit(0 if json.load(open(sys.argv[1]))==json.load(open(sys.argv[2])) else 1)' \
  "$R/hooks-installed.json" "$R/hooks-again.json" \
  || { echo "FINISH_ERROR: hook targets don't round-trip between $SRC and $NOW" >&2; exit 1; }
# ... and the classes.
python3 -I "$ROOT/tools/obf_remap.py" strip "$OFFICIAL" "$R/strip.tsv.gz"
remap "$R/compiled.jar" "$R/source.jar" "$R/strip.tsv.gz" "$R/report-source.txt"
(cd "$R/stripped" && "$JDK/bin/jar" xf ../source.jar && rm -rf META-INF)
rm -rf "$WORK/classes"
"$JDK/bin/java" "$ROOT/tools/HookNames.java" strip "$R/stripped" "$WORK/classes"
if "$JDK/bin/javap" -c -p -cp "$WORK/classes" $(cd "$WORK/classes" && find . -name '*.class' | sed 's#^\./##; s#\.class$##; s#/#.#g') \
     | grep -q "bitwig/obf/"; then
  echo "FINISH_ERROR: compile-jar names left in the classes" >&2; exit 1
fi
echo "FINISH_REMAPPED_OK checked against the installed Bitwig ($NOW), classes and hooks in $SRC names"
