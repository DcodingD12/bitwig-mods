#!/bin/sh
# BML's name check of a built mod for every Bitwig version on macOS, Windows and Linux (names only, read only).
#
#   sh tools/build-mod.sh zoom-toggle && sh tools/check-platforms.sh zoom-toggle
#
# Windows/Linux tables are kept in build/bml-maps/<BML version>/ (not committed) and downloaded only if missing.
set -eu
MOD_ID="${1:?usage: sh tools/check-platforms.sh <mod-folder>}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
VERSION="${BML_VERSION:-0.36.0-dev.17}"
BML="${BML:-$HOME/Library/Application Support/PatchbayLauncher/installs/BML-$VERSION-macos}"
CACHE="$ROOT/build/bml-maps/$VERSION"
USES="$ROOT/build/$MOD_ID/translate/uses.tsv"
HOOKS="$ROOT/build/$MOD_ID/translate/hooks-ref.json"
[ -f "$USES" ] || { echo "build the mod first: sh tools/build-mod.sh $MOD_ID" >&2; exit 1; }
ls "$CACHE"/windows-*/remap/*.tsv.gz "$CACHE"/linux-*/remap/*.tsv.gz >/dev/null 2>&1 \
  || python3 -I "$ROOT/tools/fetch_maps.py" "$VERSION" "$CACHE"
status=0
for remap in "$BML"/maps/macos-*/remap/macos-6.1.4__macos-*.tsv.gz "$CACHE"/*/remap/*.tsv.gz; do
  python3 "$ROOT/tools/check_uses.py" "$USES" "$HOOKS" "$remap" || status=1
done
exit $status
