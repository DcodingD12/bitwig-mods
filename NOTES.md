# NOTES – Bitwig mods for Patch Bay (BML): current state

Short version (2026-12-22). Full history, hook details and reasoning: `NOTES-archive.md` (search it, never read it whole;
its section titles use the same mod names). Search it before changing a hook.

## Environment
- Installed: Bitwig 6.1.10 (macOS). Sources STAY in 6.1.7 names; the tooling translates (decision 2026-12-05).
- BML: tooling default is 0.36.0-dev.17 (`MAPS_BML`); user installs under `~/Library/Application Support/PatchbayLauncher/installs/`.
  JDK 25: `/opt/homebrew/opt/openjdk@25`. Log: `~/Library/Logs/Bitwig/BitwigStudio.log`.
- Build: `sh tools/build-mod.sh <mod>` -> `out/<mod-id>/`. Name check: `sh tools/check-platforms.sh <mod>`.
- Tests: `sh tools/test-java.sh <mod>`, `python3 -m unittest discover -s tools`, probes `probe-layout.sh`, `probe-master.sh`, `probe-pinned.sh`.
- Newer Bitwig: build-mod.sh uses `finish-remapped.sh` (needs map `macos-6.1.7__macos-<new>`); probes use `probe-jar.sh`.
  Classes that only exist in newer versions can't be used. 6.1.10: names OK, only some mods tested in Bitwig.
- `build/bitwig-compile.jar` (6.1.7) is irreplaceable: never delete, regenerate, share or commit. Keep `build/bml-maps/`.
- `out/` keeps the newest ZIPs; delete old ones only after asking.

## Rules learned (all mods)
- All `@Hook` methods of a mod in ONE class (a second class -> NoSuchMethodError; finish_manifest.py refuses).
- Offline check (`loader/prepare-mod.sh`) overwrites BML files: only after asking, or on a copy. PREPARE_OK does not catch missing hook methods.
- Two mods must not REPLACE_CALL the same call (preparation stops); only INVOKESTATIC can be chained.
- ALWAYS check every UNRESOLVED method from make_uses against the map packs (USES_OK ignores them).
- `build-mod.sh` fails if the repo path contains a space; mod folder names only `a-z 0-9 -`.
- Read classes from bitwig.jar, never unzip it on macOS (names differ only in case).
- Never call `CmH.cov()` from a click handler (fatal crash); restore by hand and close the step. (track-height-lock and
  pinned-tracks still call it in error paths.)
- No `getSimpleName()`/reflection in log lines (breaks the round trip). `m32.beI` needs `uB1`-typed values.
- Patching `bai.Gef` gives ClassFormatError: change the finished widgets instead.

## Mods (version = ZIP in out/)

### track-height-lock (0.3.3)
- Lock per track via `(L)`/`[L]` in the name or `#lock` in the comment; menu needs Framework "Actions and Menus"; no undo entry.
- Reference 6.1.4; not available on 6.0, 6.1, 6.1.1.
- Open: no Bitwig test recorded; automation lanes not locked; zoom shortcuts may look wrong briefly; older undo steps can restore old marks.
- Not wanted: lock symbol.

### track-spacer (0.2.9)
- Pure gap via comment tags `#spacer-before/-after[=N]`; groups, effect and master tracks included; no undo entry; copies lose tags.
- User-tested 6.1.7. Open: menu on effect/master headers, fold animation and undo history not individually confirmed.
- Don't retry: empty spacer track (rejected), spacer in its own holder box (0 px wide), spacer inside the header's bvc row (colour stripe), external file for tags.

### timeline-wheel-zoom (0.3.2)
- Wheel over arranger and detail-editor ruler zooms smoothly; constants in `ZoomSettings` (`DETAIL_EDITOR` switch).
- Open: detail editor zoom not confirmed in Bitwig.
- Don't retry: reading `drf.Sye()` (missing in 6.1.4); applying each wheel event at once (choppy).

### zoom-toggle (0.5.2)
- One key: zooms the selected clip(s) (track height = half the view, width to the arranger end), again: back.
  Nothing happens without a selected clip or after a click in an automation lane. Needs 6.0.11 or 6.1+.
- User-tested 6.1.7 (0.5.1).
- Don't retry: restoring exact heights with `gPa()/BBg()` (tracks grew); following the track selection; automation-lane zoom via
  `btR` ancestor of the click (never recognised).

### pinned-tracks (0.2.1, same feature set as 0.2.0-dev.6)
- `#pin` in the comment, fixed area with own scroll bar and draggable edge; drop into it pins, drop below unpins. 6.1.4 and 6.1.7+ only.
- dev.5 user-tested OK. Open: unpin by drop, multi/group drags, insertion line.
- Conflicts with compact-expanded-groups (both replace `aZD.XzC()`).
- Don't retry: patching only the header column (all four columns needed); bars inside box5 (off screen); `dVg` draws no scroll bar;
  `Dix(n)` is only a minimum; pinning the selected tracks after any `WNY` drop (use `PPR` drag data).

### mixer-hide (0.3.2)
- Eye button and menu hide tracks in the mixer only (`#mixhide`), no undo entry. User-tested 6.1.7. Not on 6.0, 6.1, 6.1.1.
- Open: Windows/Linux test.

### master-strip (0.6.2)
- Master channel fixed at the right edge (second mixer panel), tall draggable fader, wide meter, button in the bottom bar. User-tested 6.1.7.
- Don't retry: `bai.wtb()` getter (not in the map; replace the `drZ.beI` call instead).

### knob-fine-wheel (0.4.1)
- Wheel fine steps on parameter-list and device knobs, volume faders, pan. User-tested up to 0.3.0 (volume).
- Open: pan, hit area, direction, undo grouping, automation write; knobs without value atom, `dOD` sliders, number fields not covered.

### browser-preview-volume (0.8.2)
- "Map to Controller" on the preview slider; MIDI read with `javax.sound.midi` (all inputs); assignment NOT saved across restarts
  (user wish); devices plugged in later need a restart. Touch call is optional (NPE in 6.1.10). User-tested 6.1.7 and 6.1.10.
- Open: Windows/Linux.
- Don't retry: hooking Bitwig's MIDI input (`zRr`, `PuP`: nothing arrives); framework menu rows (only go to the bottom).

### bypass-master-effects (0.1.1)
- Export option that switches master devices off while rendering. User-tested 6.1.7. Open: cancel/failure.
- Don't use the 15th `dXL.IvP` in `cKJ.Gef` or `lKW.Gef` (taken by stem-export-bus-fx).

### new-track-output (0.3.1)
- New, dropped and copied tracks go to the track tagged `#newtracks`; "Add Pre-Master"; groups route to parent/Pre-Master. Works on 6.1.10.
- Open: undo behaviour, drop redirect (separate undo step).

### meter-colors (0.2.0)
- Own meter colours and dB borders (Settings > Mods). Confirmed on 6.1.10.

## Removed
- listen-bus (replaced by bypass-master-effects), zoom-to-clips (source in commit 15a5a30).
