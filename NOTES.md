# NOTES – Bitwig mods for Patchbay (BML)

## Environment
- BML 0.36.0-dev.13 at `/Applications/BML-0.36.0-dev.13-macos` (docs: `docs/sdk/README.md`, mod kit: `modkit/`).
- Bitwig Studio 6.1.7 macOS, jars at `/Applications/Bitwig Studio.app/Contents/Java/`.
- JDK 25: `/opt/homebrew/opt/openjdk@25` (only used inside the scripts, no shell configuration changed).
- Build: `sh tools/build-mod.sh <mod-folder>` -> `out/<mod-id>/` (helper.jar, mod.json, README.md).
  The compile jar `build/bitwig-compile.jar` is created by the first build (never share/commit it).
- Name check on every platform: `sh tools/check-platforms.sh <mod-folder>` after a build (Windows/Linux tables stay in `build/bml-maps/`).
- Tests: `python3 -m unittest discover -s tools` (manifest script, translate_hooks, obf_remap, view_jar), `sh tools/test-java.sh track-height-lock` (lock rule),
  `sh tools/test-java.sh track-spacer` (spacer tags + plan + copy rule), `sh tools/test-java.sh timeline-wheel-zoom`,
  `sh tools/test-java.sh zoom-toggle` (follow-the-selection state), `sh tools/test-java.sh pinned-tracks` (pin tag, divider colour),
  `sh tools/test-java.sh knob-fine-wheel` (wheel steps), `sh tools/test-java.sh mixer-hide` (hide tag + eye click), `sh tools/test-java.sh browser-preview-volume` (CC rule),
  `sh tools/probe-layout.sh` (layout + painting with Bitwig's real classes, arranger list bytecode check),
  `sh tools/test-java.sh master-strip` (fader height), `sh tools/probe-master.sh` (master-strip fader layout),
  `sh tools/test-java.sh new-track-output` (tags, redirect rule),
  `sh tools/probe-pinned.sh` (pinned-tracks: visibility rules, area layout, divider colour with Bitwig's real classes).
- All `@Hook` methods of a mod must be in ONE class (the manifest's single helper class); `finish_manifest.py` refuses
  more. The offline check (PREPARE_OK) does NOT notice a hook call that points to a missing method.
- `build-mod.sh` only accepts mod folder names of `a-z 0-9 -` that contain a `mod.json` (checked before its `rm -rf`).
  `invert_remap.py` reads `$BML`, `make_uses.py` reads `$JDK` (defaults as before).
  Known: `build-mod.sh` still fails if the repo path contains a space (javac `@sources.txt`); `test-java.sh` handles it.
- Offline check (`loader/prepare-mod.sh`) overwrites `loader/mod-runtime` in the BML folder -> only after asking.
- **Since 2026-12 Bitwig 6.1.10 is installed** (log: "Starting application version 6.1.10", Patch Bay BML dev.17 has a
  `macos-6.1.10` map pack). Decision (2026-12-05): the sources of all mods STAY in 6.1.7 names; the tooling translates.
  `build/bitwig-compile.jar` is the 6.1.7 one (made 2026-11-14): never delete or regenerate it, there is no 6.1.7 jar any
  more (build-mod.sh refuses to make a new one from another version). Rejected: moving all sources to 6.1.10 names
  (hand work in 12 mods incl. @Hook strings and probes, would repeat with every Bitwig update).
- Build with a newer Bitwig: `build-mod.sh` compares build.json `translate_to.installed` with Info.plist and, if they
  differ, calls `tools/finish-remapped.sh`: `tools/HookNames.java` translates the @Hook `method`/`call` strings (and
  refuses any Bitwig class/member without a row in BML's official `macos-6.1.7__macos-6.1.10` remap), BML's helper
  remapper translates the rest, `modkit finish` checks against the REAL installed jar, hooks.json is translated back
  (round trip checked) and the classes get plain 6.1.7 names without the kit's annotations.
  `translate-mod.sh` then builds the 6.1.4 release as before; its inverse remap takes the class hierarchy from the
  compile jar (from the 6.1.10 jar, inherited calls like `zwV.wze` would silently stay untranslated).
  With 6.1.7 installed the scripts behave as before.
- Probes with a newer Bitwig: `tools/probe-jar.sh` makes `build/bitwig-view-macos-6.1.7.jar` (`tools/view_jar.py`: the
  installed jar renamed back to 6.1.7 names; tests only, never share it). The probes themselves are unchanged. Limit:
  they now check 6.1.10's code under 6.1.7 names.
- Verified 2026-12-05: all 12 mods build; for the 11 built earlier with the real 6.1.7 jar
  the released helper.jar code and uses.tsv are identical, mod.json and hooks.json equal apart from list order and
  the modkit version. All Java tests, `python3 -m unittest discover -s tools` (14) and the three probe scripts pass.
- Name check 2026-12-05 (`check-platforms.sh`): all 12 mods have every name on macOS 6.1.10 (names only; NOT tested in
  Bitwig 6.1.10, offline check not run). No Windows/Linux 6.1.10 tables in `build/bml-maps/` -> unchecked there.
  Older gaps as before: track-height-lock / track-spacer / mixer-hide not on 6.0, 6.0.11 (+ macOS 6.1, 6.1.1 for the
  first); pinned-tracks only macOS 6.1.7 and 6.1.10 (Windows/Linux 6.1.4, 6.1.7); zoom-toggle not on 6.0.
- Next Bitwig update: needs a BML with the map pack `macos-<new>` containing `macos-6.1.7__macos-<new>`; set `MAPS_BML`
  (default in finish-remapped.sh, probe-jar.sh, translate-mod.sh: BML 0.36.0-dev.17). New code for newer Bitwig
  features must still be written in 6.1.7 names (classes that only exist in newer versions can't be used).

- 2026-12-05: READMEs shortened, every mod's patch version raised and released again (same code as the previous
  releases, which were replaced); `out/` holds only the newest ZIPs after a release.
  `build/` was cleaned: only `bitwig-compile.jar` (irreplaceable) and `bml-maps/` must stay; the rest is regenerated.

## Mod: track-height-lock (lock the track height)

### Findings (Bitwig 6.1.7, read only)
- Track height in the arranger = property `clip_lane_height` (int, default 43) in a track's display settings:
  data class `ydZ` (base `Sc`, field `Sc.y3f`), meta class `ctK`.
- Setter chain: `Sc.Gef(int)` -> `Sc.Heb(int)` (clamps) -> `Sc.iMb(int)` (only on change) -> `Sc.PJ3(int)` (writes, undo, informs the UI).
- Ways to get there:
  - Dragging the track edge: `bvd` (resize callback `dYW` of widget `dYU`) -> `zCn.Gef(int,bool)` = `kRM.Gef` -> `sJU.BBg` -> `qxz.beI` -> lambda -> `ydZ.Gef(int)`.
  - Dragging with modifier (all tracks): `bvd` -> `uVN.sCA(int)` -> `GJy.sCA(int)` -> per track `ydZ.Gef(int)`.
  - Zoom shortcuts `arranger_zoom_in/out_lane_heights_all/_selected` (actions in `aCZ`): `aGq`/`buZ` -> widget `dYU.BBg(long)` (+20 px), binding -> `ijY.setIntegerValue` -> `dfT.Gef` -> `ctK.Gef(ydZ,..)` -> `ydZ.Gef(int)`.
  - New track: `oKd` sets `last_clip_lane_height` (from `Dbp`) via `bjq.Gef(int)`.
  - Undo/sync: `ctK.beI(ydZ,..)` -> directly `iMb` (bypasses the hook).
  - Loading: `ctK.sCA(ydZ,..)` writes the field directly (bypasses the hook).
- Separate from this: automation lanes (`Xsy`, property `arranger_automation_editor_height`), detail editor (`ucp`/`t3h` `lane_height`).
- Track: `ydZ.p1J()` -> `sJU`; name `rMD.cb_()` (displayed_title), title `rMD.eXf()`, comment `rMD.wze()`.
- Names in 6.1.4 (macOS): Sc=`Hea`, ydZ=`hPk`, sJU=`zwV`, rMD=`cXR`, Heb=`TtY`, iMb=`fJR`, p1J=`Pgx`, wze=`AgD`, cb_=`ca_`.

### Context menu (version 0.2.0-dev.1)
- Framework "Actions and Menus" (`action-menu-composition-framework` 0.8.0-dev.1, installed in the BML folder,
  already prepared successfully for macOS 6.1.7 on this machine). Menu: `Menu.selection("track")`.
- Registration in `mod.json` (`registrations`) + `package/actions.properties` -> `TrackHeightLockActions`.
- Tracks from the menu: `context.selection()` is `bju` -> `bju.unz()` = `GRp` -> `GRp.MgQ()` = list (tracks = `sJU`).
  Pattern taken from BML's mod `hibernate-tracks` (6.1.4 names there: `big.UNj()`, `ICh.FzB()`).
- Setting the comment: `rMD.Heb(String)` (public, like Bitwig's own operation
  `channel_properties.operations.change_comment` in `FMm`). Getter `rMD.wze()`.
- Undo: `CmH.beI("<step name>", false)` opens a step, `CmH.beI(false)` closes it,
  on failure `CmH.cov()` (undo). Project via `sJU.cc_()`. (6.1.4 names: `g2L.cfM(String,Z)`, `cfM(Z)`, `Mb2()`.)
- `LockRule`: `#lock` only counts as a whole word (`#locked` doesn't). `withTag` appends " #lock",
  `withoutTag` removes every `#lock` plus exactly one space next to it, everything else stays the same.
- Bitwig shows track comments in the mixer (comment section) and in the inspector.
- `tools/build-mod.sh` now puts `classpath_mods` from build.json (the framework's helper.jar from BML/mods) on the class path.
- 0.2.1-dev.1: English menu texts ("Lock track height" / "Unlock track height"), author "Silent Orbit" (kept).

### Name mark " (L)" (version 0.2.2-dev.1)
- Title setter: `rMD.d_(String)` (Bitwig's own rename `channel_properties.operations.change_title` in `FMm`
  calls `gEH.d_`). Title getter `rMD.eXf()` (field `scr`, may be empty). Displayed name `rMD.cb_()`
  (`displayed_title`, computed separately by Bitwig, not right away in the setter).
- Lock: comment + " #lock" and title + " (L)" in the same undo step. Without a title of its own, the
  displayed name + " (L)" is set as the title (after that the name is fixed and no longer follows the device).
- Unlock: removes `#lock`, and `(L)`, `[L]` and the lock emoji from the title (each plus one space).
  The menu shows "Unlock" as soon as the comment OR the title/displayed name has a mark.
- `(L)` only counts as a word of its own (regex: no letter/digit right before/after): `(LFO)`, `Bass(L)` don't count.
- The lock check lives in `TrackLock` (no framework dependency), so the hook locks even without the framework.
- ZIP: `out/track-height-lock-0.2.2-dev.1.zip` (folder `track-height-lock/` at the top).

### Without undo (version 0.2.3-dev.1)
- Undo recording: every attribute change reports through `ytz.beI(dgs, ytz, String)` to the observer
  `dgT` (belongs to the undo writer `dgR`). `dgT.aboutToChangeAttributeValue(dgs, ytz, String)` only records
  if `dgs.dvk()` is true (flag bit 16 in the constructor value) and no undo/redo is running (`dgR.PJ3`).
- Flags: title 410 and comment 410 (undoable), displayed_title 385, is_modified 385, clip_lane_height 394 (not undoable).
- Without an open undo bracket, `diF.beI(dfz, ytz, Object)` still creates an entry: either a step of its own
  or (for some properties) appended to the PREVIOUS step -> leaving out the bracket is not enough.
- No public API to remove an undo step (`diF`; the history is also kept on disk).
- Solution: hook `lock-marks-without-undo` = REPLACE_CALL in `dgT.aboutToChangeAttributeValue(Ldgs;Lytz;Ljava/lang/String;)V`
  on `dgs.dvk()Z` (1st call). Returns false only while `TrackHeightLockHooks.runWithoutUndo(...)` runs, only on the
  calling thread, only for the attribute objects `rMD.RiZ().jTs()` (title) and `.mEL()` (comment).
- Afterwards `TzU.nhI(true)` = `is_modified` (not undoable itself), so Bitwig asks to save when closing.
- Undo/redo of other steps simply sets the stored old/new value (`dhd` -> `JDx.Gef(Object)`) without any check
  -> no crash/abort, but older steps can set name/comment back to an old state (mark gone or back).

### Reference 6.1.4 (version 0.3.0-dev.1)
- Only the 6.1.7 macOS jar is available; no 6.1.4 jar, no BML workspace (SourcePorter, port_manifest.py, mod_uses.py are missing).
  Map packs in the install only for macOS targets (6.0–6.1.7), no Windows/Linux packs.
- Approach without a 6.1.4 jar: the source stays in 6.1.7 names, build + modkit finish against the real 6.1.7 jar; then
  `tools/translate-mod.sh` (called by build-mod.sh, controlled by build.json `translate_to`):
  1. `tools/invert_remap.py`: inverse of `maps/macos-6.1.7-map1/remap/macos-6.1.4__macos-6.1.7.tsv.gz`
     (uniquely invertible, 639 537 mappings), H rows from the 6.1.7 jar -> `build/macos-6.1.7__macos-6.1.4.tsv.gz`.
  2. BML's `loader/tools/bitwig-helper-remapper.jar` translates helper.jar to 6.1.4 (0 warnings).
  3. `tools/translate_hooks.py` translates the hook targets, `finish_manifest.py` builds mod.json, `tools/make_uses.py` writes uses.tsv
     (declaring class via the 6.1.7 hierarchy, strictly checked against the remap).
  4. Checks: code round trip (back with the official remap = same code as the 6.1.7 build), hook round trip,
     `tools/check_uses.py` against all installed packs (read only).
- Result: available on macOS 6.1.2, 6.1.3, 6.1.4 (reference), 6.1.7. Not available on 6.0, 6.1, 6.1.1: the only missing name is
  `AJH.Z1C(Z)V` (6.1.4) = `TzU.nhI(Z)V` (6.1.7) = setter of `is_modified`.
  Possible way out (not built in, behaviour should stay the same): `TzU.iUU().setBoolValue(true)`
  (6.1.4 `AJH.Guv()` + `lBQ.setBoolValue`), both names exist in 6.0/6.1/6.1.1; test on 6.1.7 first.
- Names 6.1.7 -> 6.1.4 (excerpt): Sc=Hea, ydZ=hPk, sJU=zwV, rMD=cXR, gEH=TL, kRM=jJs, kd=Zb1, CmH=g2L, TzU=AJH,
  bju=big, GRp=ICh, dgs=dfg, dgm=deZ, dgT=dfL, ytz=oDc; Heb(I)=TtY, iMb=fJR, p1J=Pgx, wze=AgD, eXf=Dq, cb_=ca_,
  cc_=cb_ (careful: shifted!), d_=d_, rMD.Heb(String)=TtY, RiZ=FXc, jTs=ucQ, mEL=tp2, nhI=Z1C, dvk=Grk, unz=UNj, MgQ=FzB.
- Offline check (`loader/prepare-mod.sh`) NOT run (overwrites loader/mod-runtime) -> user step.

### Decisions
- One hook: `REPLACE_CALL` in `Sc.Heb(I)V` on the call `Sc.iMb(I)V`. Locked track -> the call is dropped.
  Covers dragging, Alt-dragging, zoom shortcuts and all bindings; loading and undo stay untouched.
- Lock per track without storage of its own: the name contains `(L)`/`[L]` (or the lock emoji) or the comment contains `#lock`.
  That way it is saved with the project automatically.
- Up to 0.2.3: `built_against` = macOS 6.1.7. From 0.3.0: `built_against` = macOS 6.1.4 (see "Reference 6.1.4").

### Status
- [x] Investigation, prototype built (`out/track-height-lock`), rule tests green.
- [x] Context menu (0.2.0/0.2.1) built and compiled.
- [x] 0.2.2-dev.1: " (L)" in the name, built, ZIP created (old 0.2.1 ZIP deleted).
- [x] 0.2.3-dev.1: lock/unlock without undo, built.
- [x] 0.3.0-dev.1: reference 6.1.4 (translated), ZIP `out/track-height-lock-0.3.0-dev.1.zip` (0.2.3 ZIP deleted).
- [ ] Offline check (deliberately not run, overwrites BML files).
- [ ] Test in Bitwig (Patchbay > Mods > Add Mod… > `out/track-height-lock`, enable Framework "Actions and Menus" too).

### Open risks
- Zoom shortcuts: the widget is enlarged first, the model refuses -> the row may briefly look wrong.
- The resize cursor still appears on locked tracks.
- Automation lanes are not locked.
- " (L)" is part of the real name: visible in the mixer, in export/stem file names, for controller scripts.
- Tracks without a title of their own: after unlocking the same name is shown, but as a fixed title (no automatic name any more).
- If the user renames a locked track and deletes "(L)", it stays locked through `#lock`.
- Without undo (0.2.3): not tested in Bitwig. Cmd+Z on an OLDER step that touched name/comment
  (e.g. a rename before locking) sets the old value -> " (L)" or "#lock" can disappear/come back.
  The lock stays as long as one mark is left. Whether the engine/controllers see the new name right away is unchecked.
- The dgT hook runs on every text change in Bitwig (fast path: just one thread comparison).

### Next steps (ideas)
1. (done: context menu)
2. Switch off vertical resizing on widget `dYU` (`is_vert_resizing_enabled`), so no cursor/drag handle appears.
3. Lock symbol: not wanted by the user.
4. Option "lock all tracks" via BML settings (`MOD.settings()`), lock automation lanes too.
5. Build against 6.1.4 names so it runs on all versions.

## Mod: track-spacer (counterpart of REAPER's "Insert spacer before/after tracks")

### Decision (0.2.0-dev.1): a pure gap, NO extra track
- 0.1.0-dev.1 (an empty audio track as spacer) was rejected by the user -> replaced completely.
- Now: an empty gap of N px above/below a track in the arranger (track header, timeline, launcher column in the arranger).
- Storage: tags in the track comment `#spacer-before` / `#spacer-after`, optionally `=N` (default 16 px, 1..400).
  Saved with the project; the menu actions are one undo step each.
- Menu (menuOnly, `Menu.selection("track")`): "Insert Spacer Before Tracks" (the first track of each block gets
  `#spacer-before`), "Insert Spacer After Tracks" (the last track gets `#spacer-after`), "Remove Spacer"
  (removes every gap touching a selected track: its own tags, `after` of the track above, `before` of the track below).
  A gap already at that spot (tag of either neighbour) -> nothing doubled. Logic in `SpacerPlan`/`SpacerRule` (tested).

### Layout findings (Bitwig 6.1.7, read only)
- Every arranger row of a (non-group) track is a `bvc` (extends `bvg` -> `bDw` ... -> `dvl`).
  Built in `bvc.Gef(YCD, bvi, aZJ)`; `bvi` is the variant: track header (`bub`/`bui`/`bum` via `buT`),
  timeline (`timeline.nSh` -> `uLT`/`IQP`, bvi `NlD`), launcher slots in the arranger (`bcW`, "arranger_matrix_track_slots_widget"),
  launcher controls (`bgI`, "track_launcher_controls_widget").
- Structure: vertical stack `dXL.sSO()` [ `dYU` (height = `clip_lane_height`, binding `YCD.rcd()->ZhV.LYs()`), automation container `dZi` ];
  last step `this.beI(dAc)` (= `dvl.beI(dAc)`, sets the row's content).
- The only reader of `ZhV.LYs()` (track height for layout) is `bvc` -> rows stack by widget sizes only;
  track header/timeline/launcher stay in sync as long as all `bvc` are treated the same.
- Spacers: `dXL.sCA(long)` appends a fixed `dZl` (unit: logical pixels, Bitwig uses e.g. 2/4),
  `dXL.Gef(min,max)` inserts at the top. `dZl.sCA(J)` = min, `dZl.MgQ(J)` = max, change -> `unz(J)` -> relayout.
  `dXL.needsGapBetweenWidgets` returns false if a neighbour is `oSd()` (a spacer) -> 0 px spacers change nothing.
- Groups: `GJy` is not a `YCD`; group header = `buH` (class of its own, height via `BPz.LYs()`). The group's master track is `wDt.smz()`.
- Comment observable: `rMD.GKF()` -> `Vyh` (new per call, attribute `kd.mEL()`), `addListener(NVD)`;
  `NVD.eventOccurred(Object)` (stable name). Setter chain `Heb` -> `iMb` -> `PJ3` -> `gNZ` fires `wLf.fireValueChanged(GKF(),..)`.
- Activate `rMD.ZRB(Z)` (6.1.4 `qoU`), delete tracks `qxz.beI(List,CmH)` (private in 6.1.7), `CmH.Gef(Collection)` (public) –
  known from 0.1.0, no longer used.

### Implementation
- Hook `track-row-spacers`: REPLACE_CALL in `bvc.Gef(LYCD;Lbvi;LaZJ;)V` on `bvc.beI(LdAc;)V` (1st call).
  Bridge `TrackSpacerHooks.setRowContent(bvc, dAc)`: puts the content into `dXL.sSO()` [dZl on top, content, dZl below], both 0 px,
  size from the comment; registry `WeakHashMap<sJU, List<WeakReference<dZl>[]>>`; one comment listener per track -> `refresh`.
  On failure -> Bitwig's original content, logged once.
- Only tracks in `group.xDy()` (main_tracks), no group master track (`group.smz() == track`) -> otherwise header/timeline could drift apart.
  Group tracks themselves were skipped in the menu (until 0.2.4).
- All `bvc` rows of such tracks get the stack, even without a tag (so tags take effect live later).
- 6.1.4 names: bvc=btR, Gef(YCD,bvi,aZJ)=MRY, beI(dAc)=cfM, dAc=dyC, YCD=iKU.

### Version 0.2.1-dev.1 (after the user's test in Bitwig)
- Problem 1: duplicating copied `#spacer-before/-after` (the comment is copied along).
  - Paths: Duplicate -> `CmH.sCA(List,Z)` -> `GJy.beI(List,int,Z,PPR,Eoh)` -> clipboard op (`gHg` subclasses
    `IdK`/`WCT`/`qHV`/`Cux`...) -> per track `GJy.beI(sJU,int)`. Copy & paste the same. Moving (`CyJ`/`M1M`) via `unz(PiT,int)`,
    but grouping/re-parenting (`PJ3(List)`, private `beI(GJy,sJU,int)`) ALSO calls `GJy.beI(sJU,int)` – with the same objects,
    sometimes briefly detached -> "has no parent" is no good test for a copy.
  - Solution: hook `copies-without-spacers` = ENTRY on `GJy.beI(Lcom/bitwig/flt/document/core/master/sJU;I)V` (6.1.4 `ruS.cfM`).
    Memory `SEEN` (WeakHashMap): on the first row build or first insert per project, mark all tracks of the project
    (`sJU.TUb()` = root group, recursively `xDy()`) as seen. An inserted track (for groups also all tracks inside)
    that was never seen = a copy -> `SpacerRule.withoutAll` via `Heb(String)`, then mark it as seen.
    Runs BEFORE inserting (the copy is not in the project yet) -> no undo step of its own.
  - Assumption: undo/redo and loading insert lists at attribute level (not via `GJy.beI(sJU,int)`); unchecked in Bitwig.
  - Tracks from other projects/presets (new to the project) also lose the tags – intended.
- Problem 2: the gap showed the blue stripe on the left (and possibly the selection colour), because the row (`bvc`/`bvV`, property
  `background_color` = `dxu.jZa()`, bound to "selected") paints over its whole height and `dZl` is transparent.
  - Solution: each spacer sits in a `dXL` box of its own with background `row.mum().SQL()` (theme "Grey 1", like the
    arranger panel `aZD` and the default row background `bvi.beI(egM)`), set via `dXM.beI(ekS)` (public).
    Children paint over the parent's background.
  - Outer box `byf(0)`: `dXL` has a default spacing of 2 px between non-spacer children (`dXM.LYs`), otherwise every track would get +4 px.
  - Unchecked: whether the stripe comes from the parent's background (then covered) or is painted as an overlay after the children
    (then it would stay visible); whether "Grey 1" matches the visible arranger black exactly; whether an empty `dXL` without padding is 0 px high.

### Version 0.2.2-dev.1 (fixes the 0.2.1 bug: no gap at all)
- User test of 0.2.1 (Bitwig 6.1.7, BML 0.36.0-dev.17 at `~/Library/Application Support/PatchbayLauncher/installs/BML-0.36.0-dev.17-macos`,
  NOT the install under /Applications): mod loaded and prepared (`PREPARE_OK ... verify`, replacement classes `bvc` and `GJy`
  loaded, `~/Library/Logs/Bitwig/BitwigStudio.log`), no exception, no `[track-spacer]` line in the log -> silent failure.
- Cause (proven): `dXU.kwH(child)` only lays out children that are spacers (`dZl`) OR whose max size has width>0 AND height>0.
  `dZl` always reports 0 across the stacking direction (`dZl.mL_()`), so a box holding only a spacer is 0 wide -> dropped.
  0.2.1 put each spacer into a holder box of its own (for the colour) -> gap always 0 px.
  Reproduced with the real classes: `track-spacer/probe/LayoutProbe.java` (`sh tools/probe-layout.sh`, read only):
  holder 16 px, row box 0 px.
- Fix: spacers as direct children again (as in 0.2.0). Colour via `dXM.beI(ekS)` on the row box itself: `dXL.beI(ijY, SZB)` paints the
  background ONLY over spacers and gaps between children, never under the content -> gap opaque in `mum().SQL()` ("Grey 1").
  `byf(0)` removed (not needed: next to spacers there is no spacing).
- Copy hook more defensive: only acts once the project is shown and recorded (`SEEN_PROJECTS`), never while loading;
  decision in `CopyRule` (tested). The hook is not part of the menu chain (menu -> comment -> listener -> gap).
- Checks: `sh tools/test-java.sh track-spacer` (incl. flow menu tag -> gap, copy -> without tag), `sh tools/probe-layout.sh`
  (`LAYOUT_PROBE_OK`), build with 2 hooks, round trip OK, name check 6.0–6.1.7 OK. Offline check (prepare-mod.sh) not run;
  but 0.2.1 with the same hook targets was prepared and verified in the real BML dev.17 install.
- Untested in Bitwig: painting of the gap colour (the probe only checks layout), whether that covers the blue stripe, copy hook in practice.

### Version 0.2.3-dev.1 (the gap in the track header was still blue)
- User test of 0.2.2: gap there, duplicating ok, but in the track header a blue stripe on the left through the gap.
- Cause (proven, `buT.sCA(YCD,GRp,aZJ)`): the track header is a SIDE-BY-SIDE box `dXL.fpX()` (spacing 1, background `egM.zzi()`)
  with [colour/selection widget `beI(zCn,Pv selected,Pv,Pv,buQ)`, bvc row]. The stripe is a SIBLING of the bvc row and as high
  as it -> a gap inside the bvc leaves it standing next to it. Can't be covered from inside the bvc.
  Other views: launcher slots (`bcS.sCA`) and launcher controls (`bgE.beI`) return the bvc directly, timeline (`nSh.sCA`)
  sets the bvc as content and colours itself (`nEh.cCV()`) -> there the bvc's box (a child) covers the parent's background.
  `buT` also inherits from `bvV` (background_color bound to "selected") -> also covered in the gaps by our box (a child).
- Fix: no spacers in the bvc inside the track header (ThreadLocal `IN_HEADER` around building the bvc); instead a box [spacer, whole header box, spacer]
  around the header's content. Hooks: REPLACE_CALL in `buT.sCA(LYCD;LGRp;LaZJ;)V` on `bvc.beI(LYCD;Lbvi;LaZJ;)Lbvc;`
  (`header-row-without-spacers`) and on `buT.beI(LdAc;)V` (`header-spacers`). 6.1.4: buT=btI, sCA(YCD,GRp,aZJ)=Hnt.
- Colour: `mum().zzi()` = theme "Grey 1" (default grey level 26 = #1A1A1A, defined in `egM` via `beI("Grey 1", 26)`) – the same colour
  Bitwig paints between tracks (track header box `buT`, timeline track list `timeline.mFm`). Passed as an egG object -> theme mods apply.
- Verified with Bitwig's real classes (`sh tools/probe-layout.sh`): `PaintProbe` builds the box like the hook, lays it out and paints it into a
  recording graphics object (proxy on `com.bitwig.graphics.ijY`): exactly the gap rectangles are painted across the full width in
  RGB 0.102/0.102/0.102, nothing under the content. `LayoutProbe`: heights correct live.
- Unverified: paint order in the real window (parents before children assumed, the standard), possible overlays after the children
  (e.g. "Muted by Audition" in `bDp`), the real picture in Bitwig.

### Version 0.2.4-dev.1 (group tracks, menu order)
- Groups: every arranger row of a group is a `buH` (header `buC`/`buL`, timeline `timeline.vak` with `pOC`, launcher `bcN`),
  built in `buH.Gef(uVN,buK,aZJ)`. Content = the whole group block: header box (colour stripe `bDm.beI(...)` INSIDE if `buK.Gef()`)
  above the fold-out container `dZi` with the child tracks (`aZJ.Iba()`). Set via `this.beI(dAc)` in two branches.
  -> hooks `group-spacers` / `group-spacers-plain`: REPLACE_CALL on `buH.beI(LdAc;)V` calls 1 and 2 (the manifest counts after the mod's own
  replacements -> both `occurrence 1`, correct according to the mod kit README). Group via `bDp.lN_()`. "Before" above the group header,
  "After" after the end of the group (open: below the children, closed: right below the header). Header/timeline/launcher all `buH` -> lined up.
  `buC` puts `buH` into a `doV` (padding 0, background Grey 0/`aZJ.DYQ()`, rounded left corners `bNN.Anf`) -> no sibling stripe,
  the background lies under `buH` and is painted over in the gaps by our box (a child).
  6.1.4: buH=btu, Gef(uVN,buK,aZJ)=MRY.
- Menu/plan: group exclusion removed (actions `lanes`). A group's master track, effect tracks and the project master stay excluded
  (not in `xDy()`). Duplicating a group: `collect` covers group + children -> tags of all copies removed (unchanged).
- Menu order: the framework sorts by action LABEL (`Registry.ORDER`, alphabetically) but shows `menuLabel`. For menuOnly the
  label appears nowhere -> labels "Insert Spacer 1 Before Tracks" / "Insert Spacer 2 After Tracks", menuLabel = real texts. IDs unchanged.
  Applies to framework 0.8.0-dev.1 (build) and 0.9.0-dev.4 (BML dev.17).
- Check: PaintProbe extended for groups (open: after-gap after header+children; closed: right after the header; only gaps
  painted in Grey 1). Build 6 hooks, round trip OK, name check 6.0–6.1.7 OK.
- Unverified in Bitwig: group look (rounded corners/frame of `buC` around the gap), animation when opening/closing,
  nested groups, menu order in the real menu.

### Version 0.2.5-dev.1 (spacers outside of undo)
- Request: insert/remove without an undo entry, undo/redo of other steps must never change a spacer.
- Decision: tags stay in the comment (saved with the project, survive Save As/autosave, duplicate logic stays,
  no migration). An external file per project was rejected (projects without a path, Save As, moving, packages -> fragile).
- Undo path (Bitwig 6.1.7, read): undo `dgR.LYs()` -> `diF.scr()`, redo `dgR.mEL()` -> `diF.Bqk()` (both with the private flag `dgR.PJ3`).
  Entry `dhd` -> `JDx.Gef(Object)` -> `dgs.sCA(ytz,String)` -> meta interface `dge.sCA(IqI,int,String)` -> `kd.sCA(gEH,int,String)`
  -> by attribute ID `gEH.PJ3(String)` (comment) -> `gNZ` (the only field writer). Apart from `kd`, nobody calls `gEH.PJ3` from outside.
  `dgO` (loading the history from disk) uses `dgR.SQL()/af()` -> deliberately NOT covered.
- Implementation (4 new hooks):
  - `spacer-tags-without-undo`: REPLACE_CALL in `dgT.aboutToChangeAttributeValue(dgs,ytz,String)` on `dgR.beI(ytz)Z` (Bitwig's own
    "don't record") -> true for the tracks in `runWithoutUndo` (this thread only). NOT `dgs.dvk()` (track-height-lock replaces that;
    two mods on the same invokevirtual would stop preparation; chaining only works for INVOKESTATIC).
  - `undo-marker`/`redo-marker`: REPLACE_CALL `diF.scr()` in `dgR.LYs()` and `diF.Bqk()` in `dgR.mEL()` -> thread counter (try/finally).
  - `undo-keeps-spacer-tags`: REPLACE_CALL `gEH.PJ3(String)` in `kd.sCA(gEH,int,String)`: during undo/redo
    `SpacerRule.keepTags(new, current)` (the spacer tags of the value written back are replaced by the current ones).
  - Menu: `runWithoutUndo` instead of an undo bracket, then `CmH.nhI(true)` (is_modified). The copy hook also removes tags without undo.
- Collision check against all mods in BML dev.17: only track-height-lock in the same dgT method, a different call -> ok.
- Availability now 6.1.2–6.1.7 (like track-height-lock): `TzU.nhI(Z)` (6.1.4 `AJH.Z1C`) is missing in 6.0/6.1/6.1.1.
- Tests: `keepTags` + simulation (set spacer silently, comment edit, undo/undo/redo/redo -> spacer stays; remove + undo doesn't bring it back).
- Unverified in Bitwig: that undo really goes through `kd.sCA` (derived from the code), undo history list/jumping in the history,
  behaviour after a restart (history from disk). Editing the tags by hand in the inspector is still undoable, but undo leaves the tags as they are.

### Version 0.2.8-dev.1 (effect tracks and the master track; tested in Bitwig 6.1.7, macOS)
- Wish: the same three menu rows for effect (send) tracks and the master track, everything else unchanged.
- Findings (Bitwig 6.1.7, read only): every arranger column is a `bCf` subclass; `bCf.Gef(uVN, aZD)` builds ONE vertical stack
  (local 9): [optional top section, track box `unz` (rows via `bCh` -> `unz(YCD)`), add-track area `bBY`, effect section `Anf`
  in a fold container `dZi` (rows via `bCg` -> `BBg(YCD)`), master row `byf` = `MgQ(np2())`, top level only].
  For HORIZONTAL panels (`aZD.WYl()`; the arranger `aZJ` returns HORIZONTAL) the master row goes straight into that stack.
  Only VERTICAL panels (clip launcher) put it into a fixed box outside the scroll view (`dVg`). -> In the arranger there is no
  separate bottom area / own height calculation: a gap in a master or effect row simply makes the list taller.
- Same row classes as tracks: header list `buZ` (`unz`->`bum`, `BBg`->`bub`, `MgQ`->`bui`, all `buT`), timeline `bvp` (`uLT`/`IQP`,
  both `nSh`), launcher slots `bDO` (`bcS`), launcher controls `bCs` (`bgE`). So the existing row hooks already see these rows;
  only `trackWithSpacers` refused them. Checked by `track-spacer/probe/ArrangerListProbe.java` (bytecode, part of `probe-layout.sh`).
- New `TrackLists.placeOf(track)`: main list (`group.xDy()`, unchanged) or "mix list" = `group.iUU()` (effect tracks) + the project's
  master (`root.smz()`, a `PiT`) at the top level only (`SpacerPlan.mixLane`, tested). A group's own master track: null (no row).
  Menu plans run per list, so FX/master gaps never double each other; the last track's "after" and the first FX's "before"
  are separate gaps (the add-track area sits between them).
- Copies: effect tracks are inserted through `GJy.beI(PiT,int)` (new effect track `beI(ILEoh)`, paste/duplicate `sCA(List,int,Z,Eoh)`,
  move `unz(PiT,int)`, `BYh`); undo/loading use `Gef(PiT,int)` via `yUc`. New hook `effect-copies-without-spacers` = ENTRY on
  `GJy.beI(LPiT;I)V` (same rule as `copies-without-spacers`). `collect` now also adds a group's effect tracks, `seeProject` the master.
- Collisions: new-track-output replaces the CALL `GJy.beI(PiT,int)` inside `GJy.beI(ILEoh)`, but its replacement still calls
  `top.beI(track, position)` (checked in its bytecode: `invokevirtual GJy.beI(LPiT;I)V`) -> our ENTRY hook still fires. No other mod
  hooks `GJy.beI(PiT,int)`. master-strip / pinned-tracks / mixer-hide hook `bCf`/`bCh`/`bCg` (lists), not the rows we wrap.
  new-track-output's `BEFORE_RETURN` on `GJy.beI(sJU,int)` already sat next to our ENTRY hook there (unchanged).
- Build: 11 hooks, round trip OK. Name check (cached tables): macOS 6.1.2–6.1.7, Windows/Linux 6.1–6.1.7 OK; 6.0/6.0.11 everywhere
  and macOS 6.1/6.1.1 missing only `AJH.Z1C(Z)V` (is_modified) – unchanged from 0.2.7.
- User test passed; not individually confirmed: the menu really opens on effect/master headers with a `bju` selection (`Menu.selection("track")`),
  the look of the gap in the effect section's fold animation, group effect tracks (if Bitwig shows them in the arranger), the gap
  around the master row at the end of the list.

### Build / checks (0.2.0-dev.1)
- `sh tools/build-mod.sh track-spacer`: modkit finish hooks=1 (target checked against the real 6.1.7 jar), remap 0 warnings,
  code + hook round trip OK, name check: available on macOS 6.0, 6.1, 6.1.1, 6.1.2, 6.1.3, 6.1.4, 6.1.7.
- Bytecode checked: the calls are the intended overloads.
- `tools/make_uses.py` doesn't know F rows/constructors (no longer relevant for 0.2.0, just a note).
- Offline check (`loader/prepare-mod.sh`) NOT run -> user step (checks among other things the bytecode verification of the hook).

### Status
- [x] Feasibility checked, gap variant built, logic tests green.
- [x] 0.2.1-dev.1: copies without spacers, gap opaque in the background colour; built (2 hooks), tests green.
- [x] 0.2.2-dev.1: gap visible again (holder box removed), colour via the row box, flow test with Bitwig's real classes green.
- [x] 0.2.3-dev.1: track header gap without colour stripe (spacers around the whole header), paint test with the real classes green.
- [x] 0.2.4-dev.1: group tracks (above the header / after the end of the group), menu Before above After; probes + tests green.
- [x] 0.2.5-dev.1: spacers without undo entry, undo/redo leaves spacers unchanged; built (10 hooks), tests green.
- [x] 0.2.8-dev.1: effect tracks + project master track; built (11 hooks), tests + probes green, tested by the user in Bitwig 6.1.7 (macOS), released.
- [ ] Offline check (needs asking).
- [ ] Test in Bitwig (Patchbay > Mods > Add Mod… > `out/track-spacer`, enable Framework "Actions and Menus" too).

### Open risks (untested in Bitwig)
- Whether all arranger lists really go only through `bvc`/`buH` – check header/timeline alignment in particular
  (effect/master: same list and row classes, see 0.2.8).
- Click/drop into the gap: belongs to the track's row (behaviour unchecked).
- Extra box level in every track row (even without a gap): possible side effects on background/hover/drag.
- Comment listener thread: assumed to be the UI thread (like all document changes from menus).
- Gaps live in the comment (visible in the inspector/mixer comment).

## Mod: timeline-wheel-zoom (mouse wheel over the arranger / detail editor ruler zooms the time axis)

### Findings (Bitwig 6.1.7, read only)
- Wheel path: macOS `CocoaTopLevelWindowHandle.handleMouseWheelEvent` -> `eqH` (window wheel event; units always
  `eqI.Gef` = pixels on macOS, a mouse notch = 15) -> `dqz.beI(eqH)`: reuses the last handler for 1 s while the mouse is
  inside the handler's widget (latching, fields `qJX`/`CtA`), else asks the widget tree -> handler `dty`, then `dty.beI(dLl)`.
- Search: `dwF.sCA(x,y,mLC,eqw)` -> `epr.beI` with post-order visitor `dwN` -> calls `dwF.beI(DDLmLC;Leqw;)Ldty;` deepest
  widget first, then parents; first non-null wins. Base `dwF` returns null. (Second path `dwF.Gef(...)`/`dwO` when
  `eqH.LYs()`, momentum-like events; `dVg.Gef` only scrolls there.)
- `dVg` (zoomable scroll view): `beI(...)` returns `sCA(axis)` = `dVm` (zoom handler) with Cmd (`eqw.sCA()`) or pref
  `drf.gMN()` (middle mouse navigation mode), else `Gef(axis)` = `dVk` (scroll). `dVm.beI(dLl)`: amount (negated if
  `drf.Sye()` = reverse wheel zoom pref), steps -> `dUD.beI(I,D)`, pixels -> `dUD.Gef(I,D)`, position = mouse along axis
  in the view -> zoom around the mouse. `dUD` = scrollbar model (controller API `ScrollbarModel`, `zoomAtPosition` = `dUD.sCA(DD)`).
- Static `dVg.MgQ(dwF, mLC)` walks up to the nearest dVg whose model on that axis is zoomable.
- Rulers: `vMG` (bars, extends `YxJ`) and `m2M` (time, extends `GmT`), both under `SiG`; only built in `PYe`.
  No class from `vMG`/`m2M` up to `dwF` overrides `beI(DDLmLC;Leqw;)Ldty;` (checked with javap).
- Arranger header: `aGm.beI(aZJ)` builds `haN` (subclass of `PES` -> `PYe`) and wraps it in `MhB` (extends `F2l` -> `dVg`);
  `MhB.qVz()` = horizontal `dUD`, also bound to the arranger's horizontal scrollbar `pQW`. Track lanes have their own `MhB`.
- `mLC`: `beI` = HORIZONTAL, `Gef` = VERTICAL (`mLC.Gef()` = is vertical). `eqw.Bqk()` = any modifier held.

### Implementation (0.1.0-dev.1)
- One hook `ruler-wheel-zooms`: OVERRIDE_INSTEAD on `SiG` for `beI(DDLcom/bitwig/base/geom/mLC;Leqw;)Ldty;`
  (manifest: ADD_METHOD, args slots `arg5`/`arg6`). Vertical wheel + no modifier + a `haN` among the parents ->
  `dVg.MgQ(ruler, HORIZONTAL).sCA(HORIZONTAL)` (Bitwig's own Cmd+wheel zoom handler); otherwise null (= old behaviour).
- Decision in `WheelRule` (tested: `sh tools/test-java.sh timeline-wheel-zoom`).
- Build: 1 hook, round trip OK, names available on macOS 6.0–6.1.7. `make_uses.py` reports the field `mLC.beI`
  (6.1.4 `LWw.cfM`) as UNRESOLVED (no F rows); checked by hand: the field exists in all 6 packs.
- ZIP: `out/timeline-wheel-zoom-0.1.0-dev.1.zip`. User test in Bitwig: works, direction fine, but choppy.

### Smooth zoom (0.2.0-dev.1)
- Why choppy: Bitwig's `dVm` applies each event at once: `dUD.Gef(int px, double mouse)` = zoom * 2^(px / `dpT.gNZ()`)
  (`dxM.Gef(IJ)`; notches: `dxM.beI(IJ)` = zoom * (1+`jTs()`)^n), then a deferred runnable (`drf.sCA(Runnable)`, only valid
  during event dispatch) sets offset = round(`dxM.beI(time, 0)` - mouse). A mouse notch on macOS = 15 px -> one visible jump.
- Names (6.1.7): `dUD.af()`/`dxM.beI()` = zoom (time per pixel), `dxM.beI(D,J,Z)` = set zoom, `dUD.PJ3()` = model (cast `dxM`),
  `dUD.VNw()` = offset, `dUD.Gak()` = visible size, `dUD.LRq()` = content size, `dUD.sCA(D)` = pixel -> time,
  `duW.beI(D,D)` = time -> pixel, `dUD.Gef(J)` = set offset (clamped by `duW.a_`).
  Frame clock like look-and-feel's SmoothScroll (6.1.4 `drd`/`dmO`/`dpM`): 6.1.7 `dsB.Gef(doe)` registers,
  `dsB.beI()` unregisters, `doe.aboutToPaint(dre)` per frame before layout, `dre.MgQ()` = seconds since last frame (0 first).
  look-and-feel's code itself is not reusable (its classes, its scroll models `dSX` = offset only), only the pattern.
- Implementation: hook returns `SmoothZoomHandler` (extends `dty`, widget = header `MhB`, so latching is unchanged).
  It turns each event into log2 zoom with Bitwig's own formula (x `ZOOM_STRENGTH`) -> `ZoomAnimator` (implements `doe`):
  `ZoomGlide` (pure Java, tested) hands out an exponential share per frame (`SMOOTHING_SECONDS`), each frame sets the zoom and
  the offset immediately so the time under the mouse stays (anchor time fixed while the mouse stays put).
  Stops if offset/zoom were changed by someone else, the view is hidden, or the zoom limit is reached.
  Any exception -> fallback to Bitwig's `dVm` for the rest of the session (logged once).
- Constants in `ZoomSettings`: `ZOOM_STRENGTH` 1.0, `SMOOTHING_SECONDS` 0.07, `REVERSE_DIRECTION` false,
  `MAX_PENDING_DOUBLINGS` 4, `FINISH_BELOW` 0.0005.
- `drf.Sye()` (reverse wheel zoom pref) has NO 6.1.4 counterpart in the official remap (pref not in 6.1.4) -> not read
  (would break 6.0–6.1.4 or hit a foreign method). Replaced by `REVERSE_DIRECTION`.
- Build: 1 hook, round trip OK, 37 names OK on 6.0–6.1.7. make_uses UNRESOLVED: fields `LWw.cfM`, `epi.cfM` (checked by hand,
  in all 6 packs) and the constructor `dsc.<init>(dve)` (constructors aren't remapped; class exists in all packs).
  Translated jar: `SmoothZoomHandler.cfM(dJN)` = 6.1.7 `dty.beI(dLl)` (correct override).
- ZIP: `out/timeline-wheel-zoom-0.2.0-dev.1.zip` (the 0.1.0 ZIP is still there; delete only after asking). Not committed.

### Open risks (untested in Bitwig)
- Offset set immediately per frame (Bitwig defers it to after the event): if the offset clamp uses a content size that is
  only updated at layout, the anchor may lag a frame; the next frame corrects it (anchor time is fixed).
- Offset is whole pixels: at very deep zoom the anchor can wobble by up to half a pixel.
- If Bitwig's follow-playhead moves the view during a glide, the glide stops (by design).
- Latching: Bitwig keeps the handler for 1 s while the mouse is inside the header `MhB`.
- The old plain-wheel behaviour over the ruler is replaced; with a modifier it is unchanged.
- Offline check (`prepare-mod.sh`) not run (overwrites BML's loader/mod-runtime) -> ask first.

### Detail editor / piano roll (0.3.0-dev.1, NOT tested in Bitwig)
- Wish: the same wheel zoom over the ruler of the detail editor (piano roll / note editor).
- Decision: COMBINED in this mod (no separate `piano-roll-wheel-zoom`). Reasons (6.1.7, read only, own ClassFile-API scanner on bitwig.jar):
  - Same ruler classes: `vMG`/`m2M` (base `SiG`) are only built in `PYe.beI(olw,bkw,OnD)`/`PYe.Gef(...)`; the existing hook on `SiG`
    already runs for the detail editor's rulers, it just answered null there (`haN` check). No ruler class is a `PYe`.
  - Same scroll view: the detail editor wraps its header in the same `MhB` (`aNi.beI(dwF, ju1, Z)` -> `MhB.beI(dwF,ju1)`);
    the first `MhB.qVz()` becomes the editor's horizontal model `aNi.ccv` (`dUD`), later ones share it (`MhB.beI(dVI)`).
    So `dVg.MgQ(ruler, HORIZONTAL)`, `SmoothZoomHandler` and `ZoomAnimator` work unchanged.
  - No second hook, no new hook target, the arranger path is unchanged (only the place check got a second answer).
- Detail editor structure: panel `baN` (string `detail_editor.no_clip_selected`) -> `baN.beI(bke,HSH)` picks one of four content widgets
  (all extend `aNi`, a widget): `aHd` (model `bka`, header `timeline.mLC`), `aKK` (`bky`, header `aeK`), `aHp` (`bkc`, header `bMt`),
  `aKU` (`bkz`, header `tic`). Header built in `aNi.Gef(HSH,bke,baN)` -> `beI(HSH,bke,SYP,baN)`. Which variant is which mode
  (notes / audio / automation, clip / track mode) was not worked out; all four are detail editor and get the zoom.
- PYe subclasses in 6.1.7: `haN` (arranger, built only in `aGm.beI(aZJ)`) and `timeline.mLC`, `aeK`, `bMt`, `tic` (built only by the
  four `aNi` subclasses above). Rule: first `PYe` above the ruler: `haN` -> ARRANGER, any other `PYe` -> DETAIL_EDITOR, none -> OTHER.
- Note: `timeline.mLC` (detail editor header) is NOT `com.bitwig.base.geom.mLC` (the axis).
- Implementation: `WheelRule.Place` (ARRANGER / DETAIL_EDITOR / OTHER), `WheelRule.shouldZoom(vertical, modifier, place, detailEditorOn)`
  (tested), `TimelineWheelZoomHooks.placeOf(ruler)`, switch `ZoomSettings.DETAIL_EDITOR` (true; false = arranger only as before).
- Collision check: no mod in BML dev.17 hooks `SiG`/`Mwz` (6.1.4). Note: BML has a "Framework: Piano Roll" (`piano-roll-framework`), it does not hook this method.
- 6.1.4 names: SiG=Mwz, PYe=dBl, haN=BrJ, MhB=Nfw, aNi=aMh, baN=aZv.
- Build: 1 hook, remap 0 warnings, round trip OK, 38 names (new: `PYe`) OK on macOS 6.0–6.1.7; same 3 UNRESOLVED as 0.2.0 (known).
  Enum switch compiles to a plain `ordinal()` tableswitch (no extra class).
- ZIP: `out/timeline-wheel-zoom-0.3.0-dev.1.zip` (0.2.1 ZIP still there). Not committed.
- User test of 0.2.0: "no input". Bitwig log: first wait (before the KeyStep was replugged) got nothing, then
  "learned CC 74 on channel 1" once, no error, no visible effect reported; after "forget" three waits got nothing.
  Cause NOT found by reading the code.
- 0.3.0: hook moved from `zRr.beI(III)` to `PuP.beI(LHub;)V` (all engine input; PuP hands it to the TOP receiver of a
  stack: `zRr` controller port or `azK`), target = the clicked slider (`context.parameter()`), and the first 20 MIDI
  messages / value changes after each "Map to Controller" are logged (`[browser-preview-volume]` in BitwigStudio.log).
- User test of 0.3.0: no MIDI at all while waiting ("saw 0 MIDI messages" at `PuP.beI(LHub;)V`, hook verified in the
  patched class). Engine input reaches Java only via `P2Z` (reader thread) -> `ohx` queue -> `usb.Anf()` -> `PuP.Gef()`.
  Why nothing arrived is unknown.
- 0.4.0: no MIDI hook any more. `MidiInputs` (plain `javax.sound.midi`, Bitwig's JVM has `libjsound`) reads all inputs
  next to Bitwig; assignment = device + channel + CC.
  Tested outside Bitwig with Bitwig's own JVM and a virtual CoreMIDI source: CC received with the device name; a source
  created AFTER the first device query is never listed (JDK on macOS without a run loop) -> restart needed. The paragraph on `zRr`/`PuP` above is history.
- User test of 0.4.0 (Bitwig 6.1.7 macOS): the slider moves with the controller.
- Open (only checkable in Bitwig): that the wheel over the detail editor ruler really zooms smoothly around the mouse; that
  Cmd+wheel there did zoom before (same `MhB`, so expected); that the note area follows the ruler (shared model `ccv`); behaviour in the
  audio/automation modes and in the detail editor in a separate window / Edit layout; the wheel over the notes stays unchanged.

## Mod: zoom-toggle (one shortcut: zoom to the selection + tall track, again: back)

### Attempt "restore exact height" REVERTED (after review, version number unchanged)
- Idea: remember lane heights (`btR`/`dYU.gPa()`), set them back with `dYU.BBg(old)` instead of 40 steps down
  (Bitwig stops at its maximum on the way up, so 40 down can end below the start height).
- In Bitwig 6.1.7 it broke: the second press did not shrink the track, further presses made it taller and taller.
  Reverted to the old 40 steps up / 40 steps down. The below-start-height case remains a known limit.
- Not understood why (probably `gPa()`/`BBg()` do not behave like the zoom step does). Needs a Bitwig-side probe before a retry.

### Tall track follows the selection (still 0.2.0-dev.1, version number unchanged, NOT tested in Bitwig)
- Wish: while zoomed, clicking another track/clip makes that track tall and the previous one small again.
- Findings (6.1.7, read only; javap + a small ClassFile-API scanner on bitwig.jar. Careful: unzipping the jar on macOS
  loses classes, names differ only in case, e.g. `aZJ`/`azj` -> always read from the jar):
  - Action chain: `aCZ.Bqr`/`Tsf` -> `aCZ.VkJ`/`gHt` -> `aZJ.beI(±1, true)` -> `aGq.beI(IZ)` -> if `bkD.unz()` (lane mode) lanes via
    `buZ.beI(I,List,List)`, else `buZ.beI(I, true, bkD.sCA())`. `buZ.beI(IZList)` visits ALL `bDm` rows below it (recursive, incl.
    groups) and steps each row whose track (`bDm.lIt()`) is in the list (`buT.beI(I)`/`buC.beI(I)`), then scrolls to the listed tracks.
    -> the selection is only a filter list; we pass our own list. No selection change, same step code, height is not undoable (flag 394).
  - No Bitwig action for "a specific track": only `arranger_zoom_in/out_lane_heights_all/_selected`.
  - `aGq` sets `bkD.beI(false)` (no lane mode) when the arranger is built. `aZJ.ocs()` = `aGq`, `aGq.UIe()` = `bkD`,
    `bkD.sCA()` = selected tracks (List of `zCn`), `bkD.Anf()` = `bkE`, `bkE.TaR()` = observable list `cxg`;
    `cxg.beI(loD)`/`Gef(loD)` add/remove a list listener (`loD` methods have real names: insertedItems, aboutToRemoveItems, ...).
    Bitwig's own `aGq.Gef(uVN)` listens to that same list.
  - Root rows widget: `aGq.gNZ` (private) = the first `buZ` found by `epr.beI(aGq, buZ.class, Consumer)` (parents before children);
    nested groups have their own `buZ` (`buC.beI(uVN,aZJ)`) inside it. Sanity check `buZ.XzC() == view`.
- Implementation: `FollowState` (pure Java, tested: `sh tools/test-java.sh zoom-toggle`), `SelectionFollower` (listener + one-shot frame
  callback `dsB.Gef(doe)` like timeline-wheel-zoom; the listener only schedules, the step runs on the next frame, several events = one step).
  - First press unchanged (Bitwig's action); before it the selected tracks are remembered as "tall".
  - Selection changed: shrink tall-not-selected by 40, grow selected-not-tall by 40 (shrink first, so the scroll ends on the new track).
    Empty selection = no change. Same tracks = no change. Lane mode (`bkD.unz()`) = no following.
  - Second press: if tall == selected -> Bitwig's `aCZ.Tsf` as before; otherwise shrink exactly the tall tracks via `buZ`.
    Fixes "the wrong track shrinks" (also when the selection changed without a follow step).
  - Loop guard: events ignored while our step runs (busy) and while one is pending; our step never touches the selection.
  - Any error: following off until the next first press; second press then uses `aCZ.Tsf` (old behaviour). Logged once.
- Build: 0 hooks, remap 0 warnings, round trip OK. Names: OK on 6.1.1–6.1.7; on 6.0 and 6.1 two names are missing
  (`bkD.sCA()` = 6.1.4 `bjp.Hnt`, `buZ.beI(IZList)` = `btO.cfM`) -> the mod is no longer available there (README requires 6.1.2+ anyway).
  The 3 UNRESOLVED `aBW` fields are the old action fields (as before). Link probe (classes loaded against the real jar) OK.
- First user test (track-selection version): following works, BUT it also followed a pure track selection (click on the
  track header / empty track row) and made tracks without clips tall. -> changed to follow the CLIP selection (below).

### Follow the selected clips instead of the selected tracks (still 0.6.0-dev.1 built; 0.4.0 user test: clip slots gone, fader stayed small)
- Wish: the tall track only changes when clips are selected; it becomes the track(s) of the selected clip(s).
  Only a track selected / click into empty space (no clips selected) = nothing changes.
- Findings (6.1.7, read only):
  - Arranger timeline selection model `bkb` (field `aZJ.Hqm`, also `aCG.fmw()`) extends `bkw` -> `bjw`: `bjw.MgQ()` = `bjs`
    (object selection = clips), `bjw.ckt()` = `bjv` (time selection). `bjs` is built on `rBG.yX3()` = `WSI` (impl `YLc`, a `GRp`).
  - Public path: `aZJ.eNb()` = `BPz` (arranger timeline, an `rBG`) -> `yX3()` (declared in `pXr`) = `WSI` -> `jvQ()` = `AAN` (a `cxg`):
    the observable list of selected objects. Same list `bjs.TaR()` returns.
  - Arranger clips: `BVS` (impl `TKq` -> `Iui`/`EdV`, concrete `eOj` and `Pb` = note clip). Clip -> track: `BVS.ZRB()` (`sct`) = `oxD`
    -> `oxD.GwM()` = ancestor of class `YCD` cast to `zCn`. Bitwig's own `bkb.scr()` maps selected clips the same way (`BVS.ZRB()`).
  - `YCD` is implemented by `PiT`, which extends `sJU` (checked with `isAssignableFrom`) -> the same track objects as in the track
    selection and the rows (`bDm.lIt()`). Group tracks have no clips.
- Change: `SelectionFollower` listens to the clip list (not the track list); a follow step takes the tracks of the selected `BVS`
  items (`FollowState.tracksOf`: each once, non-clips skipped). No clips = no change (`FollowState.follow` with an empty list).
  First press and second press unchanged (tall = selected tracks at the first press; back: `aCZ.Tsf` if tall == selected tracks,
  else shrink exactly the tall tracks). Lane mode (`bkD.unz()`) still = no following.
- Build: 0 hooks, remap 0 warnings, round trip OK, 48 names OK on 6.1.1–6.1.7; 6.0/6.1 still missing the same two names. Link probe OK.
- ZIP: `out/zoom-toggle-0.2.0-dev.1.zip` (replaced). Not committed.
- Open risks (untested in Bitwig): whether the clip list fires on every clip click (also on re-selecting); clips selected in the
  launcher or in the detail editor are a different selection (not followed, intended); selecting only automation points / a time range
  is no clip -> no change; whether the frame callback comes promptly; Z back after following: Bitwig's "zoom to fit selection or previous"
  decides the time axis; shrinking only (no grow) scrolls to the shrunk track; deleted tracks in the tall list are simply skipped.

### First press: only tracks with a selected clip (still 0.6.0-dev.1 built; 0.4.0 user test: clip slots gone, fader stayed small)
- User test of the clip-follow version: following on clip clicks works. Left over: a click into empty space selects a track
  (without a clip); Z then made THAT track tall, because the first press still ran `aCZ.Bqr` on the track selection.
- Change (`ZoomToggleActions`): the first press reads the tracks of the selected clips (`SelectionFollower.selectedClipTracks`,
  same path as the follow step) and decides with `FollowState.firstPress` (tested):
  - no clip selected -> NOTHING: return at once (launcher, time axis, `zoomed` untouched, nothing half done);
  - clips selected -> CLIP_TRACKS: launcher hidden as before, `buZ.beI(+1, true, clipTracks)` x 40 (same step size as `Bqr`),
    `aCZ.Or` as before, following starts with tall = the clip tracks;
  - clip tracks unknown (lane mode, no view, error) -> BITWIG_ACTION: `aCZ.Bqr` x 40 on the selected tracks as before, tall = selected tracks.
  - If the `buZ` step fails (rows not found / exception before a step) -> fallback `aCZ.Bqr`, tall = selected tracks.
- Way back unchanged: `aCZ.Tsf` only if tall == selected tracks, else shrink exactly the tall tracks (never another one).
- Build: 0 hooks, remap 0 warnings, round trip OK, 48 names OK on 6.1.1–6.1.7 (6.0/6.1: same two missing names).
- ZIP: `out/zoom-toggle-0.2.0-dev.1.zip` (replaced). Not committed.
- Open: the first press no longer checks via Bitwig's action whether the arranger handles it (the arranger panel around the focus
  and a shown arranger view are still required); "Zoom to Fit Selection or Previous" still decides the time axis by itself.

### Track height fits the arranger (0.4.0-dev.1)
- Wish: the tall track always fits the arranger window, small or big, never higher than the visible area.
- Findings (6.1.7, read only): `dwF.cBV()` = widget height, `rtK()` = width. Row step `buT.beI(dir)` =
  `dYU.BBg(dYU.gPa() + 20*dir)` (BBg = absolute size). `buZ.beI(IZList)` flushes the layout (`drf.cIi()`) before scrolling,
  so the row height should be fresh after a step (inferred). Visible height = `aGq.rcd()` (scroll view); row = shown `bDm` with `lIt()`.
- Implementation: `HeightFit` (pure Java, tested): share = viewport / tracks, steps = floor((share - row height) / 20),
  made steps remembered per track and undone on the way back; a minimum/maximum stop is measured and not counted.
  Any problem on the first press -> old behaviour (40 steps). A clip click while zoomed fits again (after a window resize).
- Open: no live refit while only the window is resized (would need a per-frame callback).

### Width fits too (0.4.1-dev.1, user test in Bitwig 6.1.7 macOS: fits exactly)
- `TimeFit`: arranger time axis = `aZJ.VsA().UIe()` (`dVg`) `.MgQ(mLC.beI)` (`dUD`). `dUD.Hqm()` = zoom to selection (`dxM.Anf()`
  range -> `beI(start, end)` using the current viewport width). `dvJ.Bqk` = `dUD.JTf()` = restore the stored view if there is one,
  else store and `Hqm()` -> not used any more for fitting. Save/restore: `af()` zoom, `VNw()` offset, `beI(zoom, true, false)`, `Gef(offset)`.
- Runs 3 frames after the key press (frame clock), so hiding/showing the launcher is laid out first. Following refits the width
  when the selected clips change.
- Name check 0.4.1 (2026-11-28, macOS incl. 6.0.11, Windows, Linux; map packs of BML 0.36.0-dev.17): OK from 6.1.1 on,
  two names missing on 6.0, 6.0.11, 6.1. All mods' README tables come from the same run (UNRESOLVED refs checked too).

### Open automation lanes (0.4.2-dev.1, NOT tested in Bitwig)
- User bug (0.4.1): zoom, open automation, press the key on/off, zoom the clip again -> only the width fitted.
- Cause (read in 6.1.7): the track step also steps every automation lane (`bub/bui/bum.beI(I)` = `bvc.beI(I)` + `sCA(I)`;
  `buC.beI(I)` = `buH.beI(I)` + every `bus`), and HeightFit measured the whole row (`bDm`) including them.
- Fix: measure and step only the clip lane (`bvc` or `buH` whose nearest `bDm` is the track's row), then `drf.EO().cIi()`;
  scroll with `dwF.beI(x, y, w, h, 0f, -1f, false)` on the lane. The 40-step fallback still steps all lanes.

### Clip zoom after working in an automation lane (0.4.3-dev.1, NOT tested in Bitwig)
- User steps: zoom clip and back, open automation, key on/off there, click clip, key -> only the width fitted (also with 0.4.2).
- Cause (inferred from the code, matches the steps): selection mode "lanes" (`bkD.unz()` = document flag `fLj.PJ3()`) stays on
  after clicking an automation lane. `selectedClipTracks` returned null then -> fallback `aCZ.Bqr`, which in lane mode steps the
  selected LANE, not the clip's track.
- Fix: selected clips are read and followed independently of lane mode; lane mode only decides what happens without a clip
  (Bitwig's step = automation lane tall, as before). `FollowState.firstPress(clipTracks, laneMode)`, tested.

### The last click decides: clip or automation lane (0.4.4-dev.1, NOT tested in Bitwig)
- User test of 0.4.3: key after clicking in an automation lane made the CLIP tall (the clip stays selected there).
  Wanted: automation lane clicked -> that lane; lane closed and clip clicked -> the clip, width and height.
- Neither the clip selection nor the lane mode flag tells which one was clicked last -> hook `remember-clicked-lane`
  (ENTRY of `dwF.Anf(Ldtt;)V`, called by `dqH` on a mouse button press; `dtt.jQ_()` = pressed widget), ancestor `btR` =
  one automation lane (`bus` holds them; `btR.beI(int)` = one 20 px step). The lane is fitted with `HeightFit`.
- Decision and clip selection are logged per first press ("zoom in: ...").
- Open: that clicks in the lane's timeline reach a widget below the `btR` (inferred), everything in the real UI.

### Clips only, half size (0.5.0-dev.1, NOT tested in Bitwig)
- User test of 0.4.4, Patch Bay's Bitwig log (`~/Library/Logs/Bitwig/BitwigStudio.log`, BML 0.36.0-dev.17): the click hook was
  composed into `dwF` but no press in an automation lane was ever recognised (`btR` ancestor never found). Reason unknown.
- User decision: zoom clips only, half the size. Automation zoom, the hook and every Bitwig lane height step
  (`aCZ.Bqr/Tsf`, which act on the selected LANE in lane mode) are removed.
- `ZOOM_SHARE` = 0.5 for height (share of the scroll view) and width (`dUD.beI(start, end)` with the selection range widened).
- Each fit is logged: "fit ...: target T, clip lane heights a -> b" (check this log first if the height is wrong).

### Full width, no key in automation lanes (0.5.1-dev.1, user test in Bitwig 6.1.7 macOS: fine)
- User test of 0.5.0: height (half) is right. Wanted: width to the end of the arranger; the key must do nothing while
  in an automation lane (lane header highlighted).
- Width: back to `dUD.Hqm()` (the 0.4.1 behaviour the user confirmed), `HEIGHT_SHARE` 0.5 for the height only.
- `LastPress`: hook `remember-mouse-press` (ENTRY `dwF.Anf(Ldtt;)V`) keeps pressed widget + `dtt.SQL()` (taken as y inside
  that widget, inferred); at the key press the y is converted with `epr.Gef(from, y, to)` into every shown `btR` and
  compared with its height. Inside one -> the key does nothing. Logged ("last press: ...") for checking.

### Name check 0.5.1-dev.1, all platforms (2026-11-30)
- `sh tools/check-platforms.sh <mod>` (after a build): macOS maps from the installed BML 0.36.0-dev.17, Windows/Linux
  tables cached in `build/bml-maps/0.36.0-dev.17/` (`tools/fetch_maps.py` downloads them only if missing, hashes checked).
- 75 names: only `btu.cfM(I)V` missing on 6.0 (all three platforms); OK on 6.0.11 and 6.1-6.1.7. The one UNRESOLVED field
  (`LWw.cfM`) is present in every pack.

## Mod: pinned-tracks (Cubase "Divide Track List") – 0.2.0-dev.6 built; 0.2.0-dev.5 tested by the user (all OK except: dragging a pinned track down keeps it pinned)

Wish: chosen tracks stay fixed at the top of the arranger (own area under the ruler, divider), the rest scrolls below.
The official Controller API can't change the UI layout at all -> only possible as a BML UI patch.

### Findings (Bitwig 6.1.7, read only: javap + a small ClassFile-API scanner on bitwig.jar)
- Arranger layout `aGj.MgQ(uVN, aZJ)` (base of the arranger view `aGq`): vertical box (`dXL.unz(0)`, `mLC.Gef` = vertical)
  [spacer, header/ruler `beI(aZJ)`, spacer, box5, spacer, footer]. box5 = `dXL.unz(1)` (vertical) [`Bqk`, `Anf`].
  `Bqk` = `beI(OnD, aZJ)` = the Global row (`bvs`, from `uVN.dNa()`), already FIXED above the scrolling list.
  `Anf` = `sCA(kwH())` = `dVg` scroll view (vertical only: `wGt(false)`, `PJ3(true)`, model `aZJ.wBT()`) around the root `buZ`.
  -> Bitwig already has "fixed area above the scrolling list"; a pinned area would go between `Bqk` and `Anf`
  (REPLACE_CALL on the 3rd `dXL.IvP(dwF)` in `aGj.MgQ`, `this`/args via an ENTRY hook).
- Horizontal time axis: not done by `Anf` (horizontal off); each lane has its own `MhB` on the shared model -> rows outside `Anf`
  follow time scroll/zoom (the Global row does exactly that). Inferred, not tested.
- Root list `buZ` (extends `bva` -> `bCK` -> `bCL` -> `bCf`): `bCf.Gef(uVN, aZD)` builds [main tracks box `unz` (synced by `bCh`
  from `uVN.rcd()`), add-track area `bBY` (`wLf`), effect section (`dZi`, bound to `fLj.rw3()`), master row]. `VsA()` = false
  (Global row not in the list). Arranger orientation horizontal (`aZJ.WYl()`) -> the root list builds NO scroll view of its own.
  `HOV()` gates effect section + master, `ocs()` main tracks + add area.
- Row creation: `bCh.beI(zCn)` -> `bCf.unz(YCD)` / `bCf.Gef(uVN)` (group), then binds the row's visibility
  `doI.beI(row.Afd(), new m32(track.Ml2(), fLj.LRq()))` (static). Insert: `bCh.beI(dwF, zCn, int)` -> `unz.BBg(row, index)`.
- Visibility: `dwF.t_(Z)` (`dxu`, field `PhR`); `dXU.kwH` skips invisible non-spacer children -> hidden rows take no space.
- Expressions: `m32` = OR, `ccS` = AND, `sFY(uB1)` = NOT, `kOl(cxg, Object)` = "list contains" (observable). All extend/implement
  `uLF`/`lIU`/`uB1` -> "row visible = Bitwig's rule AND (pinned / not pinned)" can be expressed with Bitwig's own classes.
- Track -> widgets: `aZJ.tWW` = `Map<zCn, drZ>` (a collection per track, `aZJ.sCA/MgQ(dwF, zCn)`) -> two rows per track tolerated.
- Drag & drop of tracks: insertion point from the hovered row's document position (`TrackHeaderInsertionPoint(uVN, UXW, int, ..)`),
  not from layout -> hidden rows don't shift drop positions.
- PROBLEM: `aGq.beI(zCn)` (track -> `bDm` row, used e.g. for scroll-to-track) = first `bDm` in tree order with `lIt() == track`,
  NO visibility check. With [Bqk, pinned, Anf] it would find the hidden copy in the pinned list. Needs a REPLACE_CALL on
  `epr.beI(dwF, twa, Z)` there with a "shown" check. Other `epr` searches for `buZ`/`bDm` (also zoom-toggle's `epr.beI(aGq, buZ.class, ..)`)
  have the same issue.

### Design (built as below in 0.1.0-dev.1): a second root list
1. Pin storage: `#pin` in the track comment (like `#lock`), menu "Pin to Top / Unpin" via Framework: Actions and Menus.
2. ENTRY `aGj.MgQ` (only `aGq`) + REPLACE_CALL 3rd `dXL.IvP` -> box5 = [Global, pinned area (second `buZ.beI(root, aZJ)` +
   divider), scrolling list]. Pinned list without effect section/master (`HOV()` false while building it) and add area (`bBY.t_` false in `fBD`).
3. ENTRY `buZ.unz(YCD)`/`buZ.Gef(uVN)` (remember list + track) + REPLACE_CALL `doI.beI(EO,uB1)` in `bCh.beI(zCn)`: only for the two
   ROOT lists, wrap Bitwig's rule with AND(pinned) / AND(NOT pinned); nested group lists unchanged (only top-level tracks/groups pinnable).
4. Fix `aGq.beI(zCn)` (visibility check), adjust zoom-toggle's `buZ` search.
- Open questions: max height / draggable divider for the pinned area; cost of a second full set of row widgets (hidden ones still bound);
  keyboard focus/auto-scroll; lane mode (`bkD`); automation lanes of pinned tracks; pinning tracks inside groups.

### Implementation (0.1.0-dev.1, 13 hooks)
- Wish (user): right-click "Pin to Top" / "Unpin", `#pin` in the comment, fixed area at the top, divider in the timeline grid
  line colour, only while at least one track is pinned. Draggable divider: later/optional (not built).
- `PinRule` (`#pin` whole word, tested), `DividerColour` (line over background, tested), `PinnedTracksActions` (menu, one undo step
  via `CmH.beI(name,false)` / `CmH.beI(false)`, like track-height-lock 0.2.0; only tracks with `QJW() == TUb()` and in `TUb().xDy()`).
- `PinnedTracksHooks`:
  - `view-build-start`/`-end`: ENTRY/BEFORE_RETURN on `aGj.MgQ(uVN,aZJ)`, only for `aGq`; ThreadLocal `Build` (root, panel, view).
  - `pinned-area`: REPLACE_CALL 3rd `dXL.IvP(dwF)` -> box5 = [Global row, area, scrolling list]. Area = `dXL.sSO()` [doV(1,0,0,0, second
    `buZ.beI(root, panel)`, background `mum().SQL()` like `aGq.kwH`), spacer 2 px], background = divider colour, `is_visible` bound to
    `m32 anyShown`. Failure -> main list's emergency switch `showAll` gets a yes value (pinned tracks show in the scrolling list again).
  - List roles: first root `buZ` (`WYl() == root`) seen during the build = MAIN (Bitwig's, from `kwH`), the one built by us = PINNED;
    WeakHashMap `bCf -> ListInfo` (no class in the chain overrides equals/hashCode: identity). Nested group lists: no role, untouched.
  - `pinned-list-without-effects`: REPLACE_CALL `bCf.HOV()` in `bCf.Gef(uVN,aZD)` -> false for PINNED (no effect section, no master).
  - `pinned-list-add-area` (`bCf.nf_()`) + `pinned-list-add-area-hidden` (`bBY.t_(Z)` in `bCf.fBD()`): add-track area always hidden.
  - `row-of-track` / `row-of-group`: REPLACE_CALL `bCf.unz(YCD)` / `bCf.Gef(uVN)` in `bCh.beI(zCn)` -> ThreadLocal `Pending(info, track, row)`
    (set AFTER the row is built, so nested lists built inside don't overwrite it).
  - `row-visibility`: REPLACE_CALL static `doI.beI(EO,uB1)` in `bCh.beI(zCn)`: MAIN `ccS(bitwig, m32(sFY(pin), showAll))`,
    PINNED `ccS(bitwig, pin)` and added to `anyShown`; `pin = new KNG(sJU.GKF(), comment -> PinRule.isPinned)` (live on the comment).
  - `row-visibility-refresh`: REPLACE_CALL `dwF.t_(Z)` in `bCf.fBD()`. `Afd()` IS `is_visible` (`dxv.HOV()`, id 7600) and `fBD` also sets
    it directly (show deactivated, focus mode) on list/setting changes -> without this hook hidden copies would show again (tracks twice).
    A row fBD shows stays shown only if our condition (map row -> condition) says yes. Other writers of 7600 are the meta setters
    `bvh`/`buJ` (= the binding itself).
  - `row-removed`: REPLACE_CALL `bCf.MgQ(dwF,zCn)` in `bCh.Gef(dwF,zCn,int)` -> row's rule out of `anyShown`.
  - `row-lookup-shown` / `lane-lookup-shown`: REPLACE_CALL `epr.beI(dwF,twa,Z)` in `aGq.beI(zCn)` and `epr.beI(dwF,twa)` in `aGq.beI(mIM)`:
    first a shown match (all parents `KrW()` up to the root, parent = `oRH()`), else Bitwig's search (closed groups etc.).
- Divider colour (verified in code): lanes' background = timeline theme `nEh` field `jTT` = theme "Grey 2" (8th arg of `kEw.beI(...)`);
  grid lines: `bqT` paints bar lines at strength 1.0 with `ju1.beI(F)` = static `ju1.beI(false, xVa())`: black (white with the light-grid
  pref `dSm.VNw()`) with alpha = grid contrast pref `dSm.CtA()`/100 (x 0.33 if `xVa()` false). The mod uses `ju1.beI(false, true)`
  (assumption: arranger lanes have `xVa()` true) mixed over "Grey 2" (`egM.beI("Grey 2").PJ3()`), as `egG.beI(name, SZB)` (the same factory
  Bitwig's fixed theme colours use; their value = `PJ3()`). Fallback "Grey 1" (`mum().zzi()`). "Grid Line (Primary)" (`egM.pKg()`) is only used
  by `timeline.tWW`, not by the lane grid.
- PITFALL found by the probe: `m32.beI(x)` with an `lIU`-typed argument compiles to `lIU.beI(lIU)` (a combinator that returns a NEW value,
  adds nothing). Always pass `uB1`-typed values to `rpU.beI/Gef`. Checked in the built bytecode (`m32.beI:(LuB1;)V`).
- Checks: build OK (13 hooks, remap 0 warnings, code + hook round trip OK), names OK on 6.1.7 (and 6.1.4 reference); 6.0–6.1.3 miss
  `bCf.HOV()` (6.1.4 `bAV.abo`) -> not available there. UNRESOLVED constructors (`SZB`, `ccS`, `m32`, `sFY`, `KNG`): constructors aren't
  remapped (known tool limit). No other mod in BML dev.17 hooks `aGj`/`aGq`/`bCf`/`bCh` (6.1.4 `aFj`/`aFq`/`bAV`/`bAX`; 398 hooks scanned).
  `sh tools/probe-pinned.sh` = PIN_PROBE_OK (rules live incl. events, emergency switch, hidden area takes no space, colour value).
  Offline check (prepare-mod.sh) NOT run (overwrites BML's loader/mod-runtime).
- zoom-toggle 0.3.1-dev.1: searches its `buZ` inside `aGq.rcd()` (the scroll view) instead of the whole `aGq`.
- ZIP: `out/pinned-tracks-0.1.0-dev.1.zip`, `out/zoom-toggle-0.3.1-dev.1.zip` (0.3.0 ZIP still there).

### Open risks (only checkable in Bitwig)
- Whether `dXL` gives the area exactly its natural height (no stretching) and the scrolling list the rest.
- Whether rows outside the scroll view really follow horizontal scroll/zoom (inferred from the Global row) and line up with the rows below
  (scroll bar gutter on the right?).
- Whether row creation for the scrolling list always happens while `aGj.MgQ` runs (roles are assigned then; later lists = no role).
- Binding + direct `t_` interplay (as Bitwig's own), focus mode, "show deactivated tracks", lane mode, track drag & drop between areas,
  selection/keyboard navigation, auto-scroll to a pinned track, performance with two full sets of rows.
- Copying a pinned track copies `#pin` (copy pinned too). Divider colour taken at build time (theme/grid pref changes need a rebuild).

### 0.1.0-dev.2 (user test of dev.1: headers stayed fixed, but the timeline/clips of pinned tracks still scrolled)
- Cause (verified in code): the arranger is made of side-by-side COLUMNS, each a subclass of `aGj` with its own
  [ruler, Global row, scrolling list, footer] (`aGj.MgQ`): `aGq` headers (list `buZ`), `aGm` timeline (list `bvp`; `aGm.Gef(box5)` wraps box5 in
  the timeline editor `Jpp` + `MhB`), `aGa` clip launcher slots (lists `bCs` x2 + slot grid `bDO` in a horizontal `dVg`), `aGf` launcher controls
  (`bCs`). Each column's scrolling list is wrapped by `aGj.sCA(dwF)` in a `dVg` on the shared vertical model `aZJ.wBT()`. dev.1 only acted on
  `aGq` (`view instanceof aGq`), so the other columns kept the pinned tracks in their scrolling list. No shared wheel handler involved.
- Fix: all four columns (`isColumn`). New hook `column-lists`: REPLACE_CALL `aGj.kwH()` in `aGj.MgQ`: the column builds the pinned list first
  (role PINNED), then Bitwig's own (role MAIN, last, so `aGq.gNZ` keeps Bitwig's list). `aGm.kwH`/`aGf.kwH` only read fields; `aGa.kwH` puts the
  EXISTING field widget `byf` (`bDO`, created in `aGa.Gef`) into a new `dVg` and registers it with `bct.beI(bwx)` (one grid only) -> for `aGa` the
  copy is built by hand like `kwH` with a NEW `bDO.beI(root, panel)`, NOT registered with `bct`, scene scroll bound to the same value
  (`doI.beI(dVg.qVz().cCV(), DIi().BBg())`). The area is now [column's pinned content as built by kwH, divider] per column.
- Roles: any `bCf` with `WYl() == root` built while `Build.building` is set (no longer `buZ` only). Build state is a stack (`Build.outer`),
  so a column build inside another can't wipe the outer one.
- Probe: `columns()` reads all concrete `aGj` subclasses from bitwig.jar (ClassFile API, JDK 25) and the `instanceof` list of `isColumn` from
  the BUILT `PinnedTracksHooks.class`; they must match ([aGa, aGf, aGm, aGq]). Would have failed for dev.1.
- Build: 14 hooks, round trip OK, 109 names OK on 6.1.7; UNRESOLVED fields `bbY.Hnt`/`bbY.cfM` (= `bdo.sCA`/`bdo.beI`) checked by hand in the
  6.1.4->6.1.7 map (present). Still 6.1.4/6.1.7 only.
- Untested: alignment of rows across columns (each column: same pinned rows + 2 px divider), pinned clip editing inside `Jpp`, launcher slots of
  pinned tracks (grid not known to `bct`), performance (now every column builds two lists).

### 0.1.0-dev.3 (user test of dev.2: scrolling OK; extra empty slot rows in the lower launcher grid; CRASH when dragging in the pinned area)
- Crash (log `~/Library/Logs/Bitwig/BitwigStudio.log`, twice): `NullPointerException: Cannot invoke "dwF.kKc()" because "<parameter1>" is null`
  at `epr.Gef` <- `epr.beI` <- `bCf.beI(dKT)` line 637 (offset 299) <- `bCf.beI(aaq,dKT)` <- `dKk.Gef(dKU)` (drag session).
  Cause (verified): with effect tracks in the project (`uVN.IDq() > 0`) and the effect section shown (`fLj.UIe()`), bCf's drop position code reads
  the effect box `Anf` without a null check; pinned lists have none (`HOV()` false since dev.1). Own bug.
  Fix: ENTRY on `bCf.beI(dKT)` and `bCf.beI(DDLdKT;)` notes "pinned list"; REPLACE_CALL on `uVN.IDq()` (3 + 1 sites) returns 0 for pinned lists
  (every `Anf` read outside the builder sits behind such a check, probe-checked). Safety net: REPLACE_CALL on the `dKm` calls in `dKk`
  (`beI(aaq,dKT)` in `Gef(dKU)` and `beI(dKT)`; `beI(ila,OUi)` in `beI(dKT)` and `sCA()`; `beI(ila,dKY)` in `beI(dKY)`): for PINNED lists any
  RuntimeException/LinkageError is logged and the drop ignored (null = no drop target, handled by dKk); other lists rethrow (unchanged).
- Reordering: drop positions come from the document via the hovered row (hidden rows work like Bitwig's own hidden deactivated tracks), so with
  the crash fixed, dragging inside the pinned area reorders the project. Pin/unpin by dragging between areas NOT built (pin stays with the track).
- Empty slot rows: Bitwig's own slot grid `aGa.byf` (`bDO`) is built in `aGa.Gef` BEFORE `aGj.MgQ` -> outside every build, no role, rows never
  filtered. Fix: ENTRY `aGa.Gef` (remember the view) + REPLACE_CALL `bDO.beI(uVN,aZJ)` there inside a short Build with the column's MAIN info
  (`MAIN_OF_VIEW`, shared with the column's later Build so the emergency switch covers it).
- Probe additions: (5) `bCf.Anf` read only in the two guarded drop methods, IDq() sites there exactly 3 + 1; (6) top-level list factories called by
  the columns outside `kwH()` = {`aGa.Gef -> bDO` (handled), `aGa.beI -> bDY` (launcher Global row: `ocs()` false, no tracks)}. Timeline (`aGm`) and
  launcher controls (`aGf`) build lists only in `kwH()` (probe), so they had no such leftover.
- Build: 27 hooks, round trip OK, 123 names OK on 6.1.7; no other dev.17 mod hooks the same methods (6.1.4 classes aEZ, aFj, aFq, bAV, bAX, dIN).
- Untested: reordering in Bitwig, drop feedback (insert line) drawn in the pinned area, dragging clips (not tracks) over pinned lanes.

### 0.1.0-dev.4 (wish: a visible gap between the pinned area and the scrolling tracks, ~20 px, in all columns)
- Area per column = outer `dXL.sSO()` [inner `dXL.sSO()` [pinned content, spacer `DIVIDER_PX` = 2], spacer `GAP_PX` = 20];
  inner background = divider colour (line right below the last pinned row), outer background = `mum().zzi()` = theme "Grey 1"
  (empty track area: `aGq.kwH` frames with `SQL()` = Grey 1, `bvp.ng_()` = `zzi()` = Grey 1; also the colour between tracks).
  Two nested boxes because a box paints its background only over its spacers/gaps (full width), never under children, and a
  box holding only a spacer is 0 wide (track-spacer 0.2.1 bug) -> no separate gap widget. Visibility bound on the outer box.
- Probe: layout (content + 2 + 20, hidden = 0) and paint (recording graphics like track-spacer's PaintProbe: inner paints
  rect 0,40,100,2 in the line colour, outer rect 0,42,100,20 in Grey 1, nothing under the content). The probe rebuilds the same
  structure itself (same calls, not the hook's code).
- Untested in Bitwig: the look, the same height in all four columns, the gap disappearing on unpin.

### Name check 0.2.0-dev.6 Windows + Linux (2026-11-29)
- Only `map.json` and `remap/macos-6.1.4__<platform>-*.tsv.gz` fetched from the BML 0.36.0-dev.17 release ZIPs (HTTP ranges),
  file hashes found in each `map.json`. `tools/check_uses.py` with `build/pinned-tracks/translate/{uses.tsv,hooks-ref.json}`:
  OK (211 names) on Windows and Linux 6.1.4 + 6.1.7; 6.1.1-6.1.3 and 6.1 miss `bAV.abo`, 6.0/6.0.11 also `dIN.Hnt`.
- The 17 UNRESOLVED fields/constructors of make_uses.py: classes and fields present on macOS 6.1.7, Windows/Linux 6.1.4 + 6.1.7.

## Mod: knob-fine-wheel (mouse wheel over knobs, volume faders and pan) – 0.4.0-dev.1
- Wish: wheel over the knob in a plug-in device's parameter list changes the value finely. Prototype.
- Findings (6.1.7): panel `widget.core.device.adZ.ZRB(U3V)` = [header `apX`, list `BYh`]; list cells `OkW` -> `apX` per parameter.
  `apX` > `apY` > `auB` (field `sCA` = knob widget `auE`) > `auC` > `awo` (value view: `mYH()` = `Wrh`, `dYz()` = assign state).
  No class up to `dwF` overrides the wheel query. `Wrh.BBg(D)` = add normalized (as controller `incrementNormalized`),
  `beI(false,true)`/`Gef(false,true)` = touch/release (as manual-mapping knob `bpb`). Device parameter `ogX.sCA(D)` clamps 0..1,
  no snapping for stepped values. `eqw`: `beI()` Shift, `sCA()` Ctrl, `MgQ()` Cmd, `BBg()` Alt, `byf()` AltGr.
- Hook `knob-wheel`: OVERRIDE_INSTEAD on `apX` for `dwF.beI(DDLmLC;Leqw;)Ldty;`; handler only inside the knob rectangle.
  Steps in `WheelStep` (0.5 %, Shift 0.1 %; tested: `sh tools/test-java.sh knob-fine-wheel`).
- Field is read as `((auB) entry).sCA` so make_uses/remap see the declaring class. UNRESOLVED fields `atr.Hnt`, `epi.cfM`
  checked by hand (F rows present in all 6 packs). Build: 1 hook, round trip OK, names OK on macOS 6.0–6.1.7.
- Offline check not run (needs asking).
- 0.2.0-dev.1: user test of 0.1.0: VST3 parameter list works, knobs on native device panels did not (only `apX` was hooked).
  Native panel knobs = panel item `aWc` -> decimal atom `G33`: view `apC` (knob field `sCA`), integer atom `hly` (only `Hmd`):
  view `aqY` (knob field `wGt`), both `awo` subclasses with a `dOS` knob. Two more hooks (`device-knob-wheel`,
  `device-number-knob-wheel`). `Hmd.sCA(D)` moves +-1 by the SIGN of the delta -> `StepCounter` (one step per notch).
  Not covered: knobs bound without a value atom (`aWc`/`aPc` building `dOS` directly), sliders (`dOD`), number fields.
- User test of 0.2.0: works (device knobs, VST3 list).
- 0.3.0-dev.1 (track volume): arranger header `buQ` -> `aoS` (fader+meter, widget field `Bqk`) or `apN` (flat slider,
  `buQ.beI(YCD)` = volume, `buQ.af(Z)` = pan); mixer/inspector -> `arA` (field `Bqk`). Volume value type = `Vne`
  (`rdi.unz()`, only class `n`), pan = `tQG`. `apN` is generic -> hooked, but answers only for `mYH() instanceof Vne`.
- User test of 0.3.0: volume works.
- 0.4.0-dev.1 (pan): pan value = `tQG` (`rdi.Anf()`, class `P2i`); shown by `apN` (`buQ.af`, `byJ`) -> hook
  `volume-pan-slider-wheel` accepts `Vne` or `tQG`; compact pan knob (`aXI`) is `apC`, already covered.
  ZIP `out/knob-fine-wheel-0.4.0-dev.1.zip`.
- Name check 0.4.0 Windows + Linux (2026-11-28): `tools/check_uses.py` OK (44 names) on 6.0, 6.0.11, 6.1, 6.1.1-6.1.4, 6.1.7
  with the map packs of BML 0.36.0-dev.17 (only the `maps/` entries fetched from the release ZIPs, hashes OK);
  UNRESOLVED fields/classes checked by hand, all present.
- Open (only checkable in Bitwig): hit area, direction (macOS natural scrolling), step size, undo grouping, automation write.

## Mod: browser-preview-volume (MIDI CC for the browser's preview volume) – 0.8.0-dev.1 (user test in Bitwig 6.1.7 macOS: all good)
- Wish: set the small volume slider of the browser's sample preview with a controller. Prototype.
- Findings (6.1.7, read only): preview widget `aYu` (builder `Gef(Aut)`, attach `sCA(Aut)`); its slider is `apN` on
  `Aut.fmw().np2().xDy().unz()` = a `Vne` volume (player's preview track). Player = `file_preview.bNN` (`Aut`).
  The controller API has no preview volume.
- Absolute set: `n2W.MgQ(D)` (normalized; `QCX.MgQ` -> `xdh.beI(D)`), `n2W.BBg(D)` adds. `eB.aT_()` is NOT the current
  value (it ends in the default of the range atom).
- Changes are posted with `Hvv.mEL().asyncExec` (UI thread), newest value wins. MIDI input: see 0.4.0 below.
- Menu: the slider (`apN` < `apt`) already opens Bitwig's parameter menu (`apt.beI(dMt,..)` -> `apr.beI(gSD,dwF,dMt)`),
  where the framework adds `Menu.PARAMETER`. "Map to Controller" / "Remove Controller Mapping" are visible only if
  the parameter is a `Vne` and the widget sits inside `aYu`. No hook needed for the menu.
  0.1.0 had the rows in the browser result menu (user wish: right-click on the slider itself).
- Stored in `MOD.settings()` `midi_cc` (channel*128+cc). 1 hook (since 0.4.0), round trip OK, names OK on macOS 6.0-6.1.7. offline check not run (Windows/Linux name check: see below).
- 0.5.0: the slider menu lists the mapping like Bitwig does. Bitwig's section = `awj.MgQ(dLW)` inside
  `awj.beI(dLW,dwF)`; row = `dLW.beI(String, click, remove)` (`close.svg` button), heading =
  `pOC(cRj.MgQ, "parameter_context_menu.controller_mappings_title", device)` (a plain String shows as empty text).
  Hooks: ENTRY on both (widget noted in a ThreadLocal, row added if it sits inside `aYu`).
- 0.5.0: the value is now set on the clicked slider AND on the volume of every connected preview player (0.4.0 log:
  "same slider as the player's: false", so after a restart the visible one might not have followed).
- User test of 0.5.0: the row shows as intended (screenshot).
- 0.6.0 (user wish): "Map to Controller" moved under "Set To Default" -> added in the same `awj.MgQ` hook with
  `dLW.beI(String, Runnable)`; "Remove Controller Mapping" dropped (the row has the x). Framework: Actions and Menus
  no longer used (its rows only go to the bottom), so a menu hook of its own here on purpose.
- 0.7.0 (user wish: Bitwig's waiting animation): it is the widget `dJK` (`MvA()` creates it, `dJE` animates itself),
  which Bitwig's mapping overlay `bbG` puts on the target. Bitwig's own mapping excludes the preview player
  (`bbV.MgQ`: false for `aYu`), so the mod adds its own `dJK` as a child of `aYu` (`dpb.iK_` lays out only its
  content) at `bbG.iK_`'s spot; hidden with `t_(false)`. While waiting the menu offers "Stop Mapping".
- 0.8.0 (user wish): the assignment is NOT stored any more (replaces "Stored in `MOD.settings()`" above and the
  restart question): blank after every Bitwig start. Old `midi_cc` / `midi_device` settings are ignored.
- User test of 0.8.0: everything as wanted.
- 0.8.2: in Bitwig 6.1.10 the touch call (`Wrh.beI(false,true)`) throws a NullPointerException (`UPl.kr1`), so nothing was set
  (the CC was learned fine). Touch/release are now optional (try/catch), the value is set anyway. User test 6.1.10 macOS: works.
- Name check 0.8.0 Windows + Linux (2026-11-28): `tools/check_uses.py` OK (47 names) on 6.0, 6.0.11, 6.1, 6.1.1-6.1.4,
  6.1.7 (map packs of BML 0.36.0-dev.17, same copies as for knob-fine-wheel); macOS the same incl. 6.0.11.
  UNRESOLVED `cPM.FzB` (field) and `nfX.<init>` checked by hand: present in all packs.
- `tools/make_uses.py` skips `javax/` like `java/` (needed for `javax.sound.midi`).
- Open: Windows/Linux untested in Bitwig (Java MIDI may get no access to an input Bitwig holds: winmm / ALSA rawmidi);
  undo / "modified" flag unchecked.

### 0.2.0-dev.1 (wishes: own scroll bar for the pinned area, drag its lower edge to resize with empty space, drop tracks there = pin)
- Feasibility (from the code): (1) yes, (2a) yes, (2b) yes with one assumption (dragged tracks = selected tracks).
- (1) Own scrolling: each column's pinned content is wrapped like `aGj.sCA` wraps the scrolling list (`dVg.MgQ`, `wGt(false)`, `PJ3(true)`,
  `ymo(false)`, `Gef(dVI model)`, `Gef(Xit())`), but with our own model `dUD.beI(panel)` (one per `aZJ`, shared by the four columns, like
  `aZJ.GwM` = `wBT()`). `Xit()` has NO row in BML's 6.1.4 map (`NO_ROW M aGj.Xit()Z` in translate) -> passed as `view instanceof aGq`
  (only aGq overrides it, true; probe-checked). The wheel goes to the nearest scroll view under the mouse (timeline-wheel-zoom findings).
  `dVg` can't be built without the running app (`drf.EO()` null) -> not probe-able.
- (2a) Resize: Bitwig's `dYU` (track rows use it: `bvc.beI(dZS, zCn, lIU)`). Verified with Bitwig's classes (no app needed for dYU/dXL):
  `dYU.beI(dZS.sCA)` = BOTTOM (dZS: beI OFF, Gef TOP, sCA BOTTOM); setters: `iMb(false)` horizontal resizing off, `BCC(false)`
  `is_vert_resizing_enabled` off, `GwM(true)` `should_enable_vert_resizing_when_user_resizes`, `Hqm(false)`
  `should_use_resized_height_when_resizing_disabled` off, `beI(5f)` handle size, `BBg(long)`/`sCA(long)` = `user_defined_pixel_height`
  (`unz`), `wBT()` reads it. Height (`dYU.Gef(mbJ)`): resizing off -> content's own min/pref/max; on -> stored height clamped to content
  [min `ohU`, max `mSD`]. Handle (`dYU.beI(eqx,DD,eqw,int)`): left button, no modifier, content min < max, BOTTOM, `wtb() || hdB()`.
  Size overrides: `iH_` preferred, `mL_` min, `nj_` max; `a_(HLP)` = width hint, `Gef(HLP)` = height hint (`dwF.Heb(mLC)`); HLP methods:
  `Gef` min, `beI` preferred, `sCA` max (`dwF.ohU/HMr/mSD`).
  PROBLEM found before building: at natural height the dYU is as stretchable as the scrolling list -> `dXL` gave it half of the height (499/500).
  Fix: `AreaHeight` hint on the drop box: min `MIN_AREA_PX` (34), preferred = pinned rows' preferred height (`dwF.iMb(mLC.Gef)`) + 22,
  max = preferred until the user dragged, then 2^40. Probe: natural 62 (rows 40), list 937; dragged 300; min 34; handle active.
  The lower edge is now the bottom of the gap (inside the dYU), not the last track's own edge (that was why dragging resized the track).
  `HeightDrag` (dYW) -> `Area.setHeight`: renews every column's hint (fresh object -> `dwF.Gef(HLP)` relayouts; `dwF.eAJ()` itself can't be
  used: `USES_MISMATCH` 6.1.4 `dve.oQi` vs 6.1.7 `eic`), then `BCC(true)` + `BBg(h)` on all four dYUs. Kept in `HEIGHTS` per project root
  (`uVN`) while Bitwig runs; applied to rebuilt areas. Pinned row shown/hidden -> listener on its rule -> `Area.relayoutAll()`.
- (2b) Drop into empty space: `PinDropBox extends dXL implements dKm` (dKm has one abstract method `beI(aaq,dKT)`) around [scroll, line] + gap.
  Bitwig's drag session asks the widget under the mouse / its dKm parent; `bCf.beI(aaq,dKT)` only returns a `TrackInsertionPoint`, the move
  is done generically by `dKk` -> the box returns `firstPinnedList.beI(x, y, UXW.beI, indexAfterLastPinned(root), dKT)` (Bitwig's own
  "end of list" builder). In pinned lists `uVN.qaW()` (end index) in both drop methods -> after the last pinned track (REPLACE_CALL, 1+1 sites).
  Pin: `dKk` asks `dKm.beI(aaq,dKT)` (our safe wrapper records the last pinned target and `aaq.Gef(WNY.class)` = track drag data, the class
  `TrackInsertionPoint.sCA()` accepts) and after the drop calls `dKm.beI(ila,dKY)` (our safe wrapper) -> one-shot frame callback (`dsB.Gef(doe)`,
  `dsB.beI()`) -> pin the arranger's selected tracks (`aZJ.ocs().UIe().sCA()`, as zoom-toggle) via `PinnedTracksActions.pinTracks` ("Pin to Top"
  undo step; already pinned / not top-level skipped). All in try/catch; a failing pinned target ignores the drop.
- Build: 29 hooks, round trip OK, 168 names OK on macOS 6.1.7 (6.0-6.1.3 still missing `bCf.HOV()`). UNRESOLVED new fields `LWw.MRY`
  (mLC.Gef), `dYf.Hnt` (dZS.sCA), `JCt.cfM` (UXW.beI) checked by hand in the 6.1.4->6.1.7 map; `dWb.<init>` = dXL constructor. Windows/Linux packs
  (fetched from BML release ZIPs for the 2026-11-28 check) are not on this machine -> not rechecked. No collision with 566 hooks of installed mods.
- Overloads checked in the built bytecode (all nested classes). Probe additions: resizable area (same calls as the hook, own copy of the hint),
  Xit overrides, qaW sites, dKm abstract count. Tests: `PinRule.indexAfterLastPinned`, `clampHeight`.
- Untested in Bitwig: everything new. Main risks: dVg's own preferred height / scroll bar look; the wheel over a non-scrollable pinned area;
  whether the drag session reaches `PinDropBox` over the empty space (vs. the list stretched to the viewport); "dragged = selected";
  Bitwig's "scroll to track" for a pinned track (may scroll the lower area); a dragged height can only go back to natural by restarting.

### 0.2.0-dev.2 (user test of 0.2.0-dev.1: only one scroll bar; dragging the boundary still made the last track taller)
- Installed version checked by the main session (hash-equal, 29 hooks composed, no log entries). Causes found in code / with Bitwig's classes:
  1. Resize (PROVEN with Bitwig's classes, probe 7b): handle size 5 px -> a press only starts the area's drag in the bottom 5 px of the
     20 px gap (y 108-112 for rows 90 + 22). The visible boundary right under the last track (where the user grabbed, screenshot) is the
     last row's own resize edge (its dYU, deepest widget) -> the track grew. Fix: `HANDLE_PX` = line + gap (22): line and gap respond.
  2. No empty space even when dragging at the right spot (PROVEN, probe 7b): `dVg.nj_` = its content's max (`uzt()`), pinned rows have fixed
     heights -> the scroll view never got taller than its rows; the line stayed under them, the extra height went below the gap.
     Fix: scroll content = [rows, spacer `sCA(0)` + `dZl.MgQ(2^40)`] (appended: rows stay on top; natural height unchanged).
  3. No second scroll bar (PROVEN in bytecode): `dVg` draws no scroll bar (`dVg.Gef(ijY)` paints only edge indicators when the model can
     scroll, `dUD.GKF()`/`DYQ()`/`fBD()`). Bitwig's visible bar is a `dUo` built by `aZJ.Gef(uVN,Z,Z,Z,aZQ)`: `dUo.beI(mLC.Gef)`, `Bqk(true)`,
     `beI(dVI GwM)`, `beI(JDx.Gef)`, laid over ALL columns with `dZo.beI(new dwF[] {LYs, bar})` (offset 733, only when `!GGt()`), so it spans
     the full height incl. the pinned area. dev.1's "scroll bar like Bitwig's" assumption (via `dVg.Gef(Xit())`) was wrong.
     Fix: timeline column (`aGm`): pinned scroll view -> `dZo[scroll, dUo(pinned model)]`; lower scroll view (Anf, at IvP #3) ->
     `dZo[Anf, dUo(aZJ.wBT())]`; hooks `panel-build` (ENTRY aZJ.Gef) + `lower-bar-only` (REPLACE_CALL `dZo.beI([LdwF;)`, occ 1) drop Bitwig's
     full-height bar only in a panel where our lower bar was built (columns are built before: aGq 189, aGa 309, aGm 332, aGf 358 < 733).
     `dZo.beI(a, b)` compiles to another method -> always `new dwF[] {...}`. `dUo` and `dVg` need the running app (theme) -> not probe-able.
- Also found while checking overloads: `Area.add` called `dYU.BBg(Object)` (boxed `Long`) instead of `BBg(long)` -> a kept height was never
  applied to rebuilt areas. Fixed (`longValue()`); scanned all classes for Bitwig calls with Object parameters: none left.
- `Class.getSimpleName()` in a log line made the round trip fail (BML's remapper routes reflection through its bridge) -> fixed names.
- Logging (once per session each, `[pinned-tracks]` in BitwigStudio.log): area built per column (handle, own scroll bar), lower area bar,
  global bar replaced, first drag (height), first drop-pin (selected / pinned).
- Build: 31 hooks, round trip OK, 181 names OK on macOS 6.1.7, new field `Dgc.MRY` (JDx.Gef) checked in the map; no collision (566 hooks).
- Only the user can check: the scroll bars' look and place (dUo needs the app), the wheel per area, dragging the line/gap, the empty space,
  drop-to-pin, and that Bitwig's own bar is gone without side effects (e.g. overlays/tools palette).

### 0.2.0-dev.3 (user test of dev.2: resizing, room, drop-to-pin work; NO scroll bar visible at all, log shows both dUo were built)
- Cause (code-proven part): dev.2 laid both dUo bars over the timeline column's scroll views, i.e. inside box5. In aGm, aGj.MgQ wraps box5
  with aGm.Gef(box5) into the timeline editor + `MhB`, and `MhB.Gef` sets `wGt(true)` (horizontal scrolling on), `PJ3(false)`. With
  horizontal scrolling `dVg.iK_` gives its content its own width (clamped to the content's min/max), not the visible width, and moves it
  sideways -> the bars at box5's right edge are outside the visible part. (Vermutet, not measurable without the app: box5 is wider than the
  view, as the timeline lanes are.) Bitwig's own bar was dropped at the same time (dev.2 hook `lower-bar-only`) -> no bar at all.
- Fix: exactly where aZJ puts its bar: the overlay `dZo.beI(new dwF[] {LYs, bar})` (hook `scroll-bar-column`, REPLACE_CALL occ 1). The bar is
  replaced by a column aligned RIGHT like the bar (`dwF.beI(JDx)`, JDx.Gef = RIGHT): [spacer top, holder (FixedHeight) + our dUo (pinned
  model, same calls as aZJ), spacer, Bitwig's own dUo unchanged]. All 0 = Bitwig's look (probe). `Area.updateBars` (frame clock, 4 frames,
  scheduled at install, after a drag and on pin changes): top = y of the timeline column's pinned dVg inside LYs (sum of `KLw()` over parents,
  `oRH()`), h = its height (`cBV()`), gap = lower dVg's y - (top + h); only while the timeline column's pinned dYU is visible, else all 0.
  Logs once: column installed, values placed, sizes after layout (w/h/visible of both bars). Bitwig's bar is never removed any more.
- Wrong assumption found on the way: `Dix(n)` is NOT a fixed size: max = the widget's own max, min = max(n, natural min) (Bitwig uses it
  as a minimum width for the launcher's scene scroller). The pinned bar's holder uses `FixedHeight` (min = pref = max). A hint directly on
  a `dUo` would likely be ignored (dUo overrides iH_/mL_/nj_), hence the holder box.
- dev.2's in-column bars removed (`withLowerBar` now only remembers the lower scroll view).
- Probe 7c: bar column layout with stand-ins (all 0 = full-height Bitwig bar at x 590/w 10; with 30/80/22: pinned bar y 30 h 80, Bitwig's bar
  y 132 h 168), Dix is only a minimum. Build: 31 hooks, round trip OK, 183 names OK on macOS 6.1.7; no collision (566 hooks).
- Only the user can check: both bars visible at the right place; thumb sizes; the log line "scroll bars after layout".

### 0.2.0-dev.4 (user test of dev.3: still one bar over both areas; reordering in the pinned area doesn't work; no orange insertion line)
- dev.3 log (once per session = only the FIRST panel): "placed: pinned bar y=43 (47 px), arranger's bar from y=113", after layout
  "pinned bar w=12 h=10 visible=false, arranger's bar w=12 h=1046 visible=false". Interpretation:
  - `visible` is NOT evidence (PROVEN in bytecode): the scroll bar base (`dUI.IKw`, flag `PJ3` set via `dUo.Bqk(b)` -> `ymo` -> `scr`) hides
    the bar with `t_(false)` whenever its model doesn't overflow (`dUD.Gak()` visible >= `LRq()` content), shows it otherwise.
  - The sizes say the spacer column wasn't laid out with the values. Vermutet: the logged column was another (not shown) panel's, and/or the
    holder/spacer changes didn't relayout the column. Not decidable from that log.
  - `dZo` lays out each child with the available size clamped to the child's [min, max] and positions it by its alignment (`dLw.beI`), so the
    overlay itself is fine (PROVEN).
- Web/other mods (read only): Patch Bay repo docs point to the Mods repo; the local sources of `all-lanes-view`/`selected-tracks-view` use
  Bitwig's "scroll view with its scroll bars" (6.1.4 `dSK` = 6.1.7 `dUr`, viewport `dTA` = `dVg`). `dUr.iK_` places its bars ITSELF with explicit
  rectangles (`dUI.beI(x, y, w, h)`, thickness `dUI.vK()`). dUr can't be used for the pinned area directly (in the timeline column it would sit in
  MhB's moved content again), but its way of placing bars is taken over.
- A: `BarLayer extends dXL` replaces Bitwig's bar in aZJ's overlay (aligned RIGHT), holds our dUo (pinned model, `Bqk(false)` = always shown) and
  Bitwig's unchanged dUo, and in its own `iK_` (after `super.iK_()`) sets both rectangles with `dwF.beI(x, y, w, h)`: pinned bar along the timeline
  column's pinned dVg, Bitwig's bar from the lower dVg's top down (both measured with `yIn` = sum of `KLw()` up to the columns widget). No pinned area
  shown / any error -> Bitwig's bar full height (old look). Relayout triggers: a fresh `Natural` hint (min/pref/max = natural) via `dwF.Gef(HLP)`
  for 3 frames after install, drags, pin changes. `iK_` must be `public` in the source (compile jar makes Bitwig's protected methods public).
  Logs up to 12 lines per layer: layer size, both rectangles, pinned model visible/content. The dev.3 spacer column is gone.
- C (PROVEN in bytecode): the orange line is computed in `aZJ.MgQ(TrackInsertionPoint)`: `buZ list = aZJ.MgQ(group)` (top level: the scrolling
  list), `row = list.beI(track)` (3 call sites), line at the row's top (`aZJ.beI(TIP)` true: before `aZD.Gef(TIP)`) or bottom (after `aZD.sCA(TIP)`),
  converted into the panel (`epr.beI`). A pinned track's row in the scrolling list is hidden -> line at a hidden place.
  Fix: REPLACE_CALL on those 3 `buZ.beI(zCn)` -> `shownRow` (the panel's other top-level list's row if this one isn't shown, `XzC()` = panel);
  REPLACE_CALL on `aZJ.beI(TIP)Z` -> while the drag session's last question went to the pinned area and the track after the point isn't
  pinned (but one before exists): false -> the line goes under the track before it (= under the last pinned track for the empty space).
- B: no code cause found. `dXL.beI(double)` (child at position) is a binary search over ALL children skipping hidden ones (`b_`) and returns the
  index in the full child list = the document index (PROVEN) -> the pinned list's drop positions are right. The drag session takes the deepest widget
  offering a drop target (`dqD`: `dwF.Gef(DD, epE)` -> dKk), i.e. the pinned list over its rows, the drop box only over empty space. Vermutet: without
  an insertion line in the pinned area the drop looked broken / went somewhere unexpected. Diagnostics: up to 10 log lines per session
  "drag over the pinned area: <target> -> insert at index N (<section>)" and "dropped on the pinned area: <target>".
- Build: 35 hooks, round trip OK, 200 names OK on macOS 6.1.7; no collision (566 hooks). Probe 7d (layer copy with stand-ins) OK.
- Only the user can check: both bars, the line in the pinned area, reordering (with the new log lines).

### 0.2.0-dev.5 (user test of dev.4: OK overall; pinned bar always shown; no orange line in the pinned area)
- Pinned bar: dev.4's `Bqk(false)` forced it on. Back to `Bqk(true)` (as Bitwig's bar). PROVEN in bytecode: `dVg.iK_` sets the content height to
  clamp(visible, content min, content max) and writes `dUD.beI(visible, content)`; the bar's `dUI.IKw` shows it iff visible < content. With the room
  spacer the content's max is unlimited (taller area: content = visible, e.g. the logged 47/47, 78/78 -> no bar) and its min is the rows' fixed
  height (smaller area: content > visible -> bar). It follows size/pin changes through the same model updates.
- Insertion line, cause PROVEN in bytecode: `aZD.beI(ijY, OUi)` paints rect = `beI(OUi)` (= `aZJ.MgQ(TIP)`) clipped to `XzC()`, and `aZJ.XzC()` is the
  header column's SCROLLING view (`aGq.rcd()`: its panel position, width to the panel's right, its height) -> the whole pinned area was clipped away
  (dev.4 only fixed the line's position). The panel gets the insertion point from the project-wide value `bMt.tWW()` (listener in `aZD.iA_`), so
  drops on the PinDropBox reach it too. Fix: hook `insert-line-clip` (REPLACE_CALL `XzC()` in `aZD.beI(ijY,OUi)`) extends the clip up to the
  timeline column's pinned dVg top (`epr.beI(dwF, IqI, dwF)` = point in the panel; `uXa(x,y,w,h)`: MgQ x, BBg y, unz w, Anf h; `IqI`: MgQ x,
  Anf y) while the pinned area is shown. Hook `insert-line-rect` logs the drawn rect. Drag log lines now only on change, up to 60 per session.
- Probe 8b: aZJ.XzC uses aGq.rcd; aZD.beI(ijY,OUi) calls XzC/beI(OUi) once each; dVg.iK_ writes dUD.beI(JJ).
- Build: 37 hooks, round trip OK, 211 names OK on macOS 6.1.7; no collision (566 hooks).
- Untested in Bitwig: the line in the pinned area (rows and empty space), the bar appearing/disappearing.

### 0.2.0-dev.6 (wish: dropping a pinned track into the lower area unpins it, mirror of drop-to-pin)
- Dragged tracks (PROVEN in bytecode): Bitwig's track drag data is the track clipboard `PPR` (`PPR.beI(List, UXW)`, `jTs()` = the tracks, the list
  Bitwig moves). `aaq.Gef(Class)` = the data is (or holds) that kind (`sxg.Gef`: isAssignableFrom or contained `SWV` items), `aaq.sCA(Class)` = that
  part. dev.2-dev.5 pinned the arranger's SELECTED tracks after a drop if `aaq.Gef(WNY.class)`; but WNY is also implemented by device data (`JSA`,
  `qAF`) and clip data (`clip.YEs`) -> a device dropped into the empty space could pin the selected track. Now pin AND unpin use exactly the
  PPR tracks; non-PPR drops do nothing (probe 8c).
- Executed drop (PROVEN): `dKk.beI(dKY)` reads its pending drop action `ila` (field `Heb`); non-null -> `ila.Gef(null)` carries the drop out;
  null -> rejected. Either way it then calls `dKm.beI(ila, dKY)` (our `safeDrop`) -> we act only if `ila != null`. Esc / no drop: no call at all.
- Area of a target (`areaOf`): `PinDropBox` -> PINNED; a list -> role of the nearest top-level list up the parent chain (also group lists inside
  it, and widgets inside the lists); else null (nothing happens). Each query stores {target, area, PPR tracks if accepted}; the drop must match the
  last query's target. Next frame (`TagAfterDrop`, frame clock): PINNED -> `pinTracks` (top-level, not yet pinned), MAIN -> `unpinTracks` (every
  dragged track with the tag, any level, also hand-written). Undo: Bitwig's move + our step = 2 Cmd+Z. Reorder inside pinned: already pinned ->
  no step; moves inside the lower area: not pinned -> no step. Effect/master zone: part of the lower list; if Bitwig rejects, ila is null.
- Insertion line generalised: the line goes on a row shown in the area the mouse is over (top-level tracks: pinned <-> pinned area), flipping
  between "top of the next track" and "bottom of the previous track" (`aZJ.beI(TIP)` replacement) both ways; fixes a lower-area drop next to a
  pinned track drawing the line in the pinned area (dev.5 would have done that).
- Log: "pinned/unpinned N of M dropped track(s) (dropped on the ... area)", drag lines now include "tracks dragged: N".
- Build: 37 hooks, round trip OK, 211 names OK on macOS 6.1.7. Untested in Bitwig: unpin by dropping, multi-track drags, group drags, the line.

## Mod: mixer-hide (eye button: hide tracks in the mixer only) – 0.3.1-dev.1 (user test 6.1.7 macOS: all good), released; 0.3.0-dev.1 BROKEN, not released; 0.2.0-dev.1 user test (6.1.7 macOS): good, but no undo wanted
- Wish (2026-11-29): eye icon in the mixer's left icon column; hides/shows the selected tracks in the mixer, not the arranger.
- Findings (6.1.7): the mixer panel is `bai`; its icon column is built by `bai.rCI()` (column = `dXL.unz(3)`, rows
  `dXL.beI(3, dwF[])`, buttons `dBC` like `bai.beI(String, lIU, lIU)`; click = `dAI.sCA(Runnable)`). Every mixer section is
  its own track list (`bCf` subclass, panel `QDQ()` = `bai`; main `bAV`, ~20 in all); rows are added by `bCh.beI(dwF, zCn, int)`
  and (effect tracks) `bCg.beI(dwF, YCD, int)`; visibility = `m32(activated, showDeactivated)` on `Afd()`, plus direct `t_` in
  `bCf.fBD()`. Bitwig ships `Resources/icons/eye.svg`. Selection: `bai.vlg()`.
- Implementation (5 hooks): ENTRY on both insert methods rebinds `is_visible` (3-argument `doI.beI`, replace) to
  AND(Bitwig's rule, NOT `#mixhide`); BEFORE_RETURN `bCf.fBD()`; ENTRY + REPLACE_CALL in `bai.rCI()`.
  Deliberately none of the calls Pinned Tracks replaces (two REPLACE_CALLs on one call can't be combined).
- Checks: Java test OK, build + round trip OK, names OK macOS 6.0-6.1.7. Offline check on a COPY of BML's loader/maps/modkit
  (BML 0.36.0-dev.13), together with the framework and all mods of this repo: PREPARE_OK. UNRESOLVED fields/constructors as
  usual (tool limit), not checked by hand against the other map packs.
- User test (2026-11-29): reported as working (no details per point).
- Open: Windows/Linux name check and test.

### 0.2.0-dev.1 (wish: eye orange AND crossed out while tracks are hidden)
- Lit state: `dCa.y3f(boolean)` ("is_selected", what `mm2()` reads). A click toggles it by itself before the Runnable
  runs (`dBY.LXi`), so the button is set again right after the click. Updates are posted with `drf.EO().asyncExec`,
  triggered by each row's hidden value, row inserts, `bCf.fBD()` and the click; "any hidden" walks all project tracks.
- Icon: own artwork `package/icons/eye_off.svg` (15 x 15, plain filled paths), switched with `dAS.byf(name)`. No hook of our
  own: actions with `.icon("eye_off")` make Actions and Menus 0.8.0 serve the file as `bml-mod-icons/mixer-hide/eye_off.svg`
  (internal naming of the framework: check after framework updates). The two menu rows show the icon too.
- Checks: Java test, build + round trip, names macOS 6.0-6.1.7 OK. Offline check on a BML copy with all repo mods, Actions
  and Menus, Preferences and Panel Management: PREPARE_OK.
- Open (only in Bitwig): icon loads at all and has the right size/colour; orange state after project load, undo, delete.

### 0.3.0-dev.1 (wish: no Cmd+Z for this mod, only mouse: eye and right-click menu)
- 4 undo hooks (9 in all; 0.3.0 had them in a second class `MixerHideUndo`, 0.3.1 in `MixerHideHooks`). Silent write: REPLACE_CALL on static `m1k.sCA(ytz)` inside `dgR.beI(ytz)` -> true for
  the tracks in `runWithoutUndo` (this thread); then `CmH.nhI(true)`. Undo/redo of other steps: ENTRY on `dgR.LYs()`/`mEL()`
  remembers the history; REPLACE_CALL `gNZ` inside `rMD.PJ3(String)` keeps the track's current tag while its field `PJ3`
  is true (`HideRule.keepTag`). Chosen so no call of Track Spacer (`dgT` `dgR.beI`, `diF` calls, `kd` -> `gEH.PJ3`) or
  Track Height Lock (`dgs.dvk`) is replaced.
- Checks: Java test, build + round trip OK. Names OK 6.1.2-6.1.7, MISSING on 6.0, 6.1, 6.1.1 (like Track Spacer).
  Offline check with all mods + 3 frameworks on a BML copy: PREPARE_OK.
- Open (only in Bitwig): no undo entry appears; Cmd+Z/redo of comment edits and Pin keep the state; "modified" mark.

### 0.3.1-dev.1 (fix: with 0.3.0 nothing could be hidden)
- Cause (user's BitwigStudio.log): `NoSuchMethodError MixerHideHooks.writeComment` - hooks in a second class were mapped to
  the first. Every comment write (also by hand or by other mods) and undo/redo hooks hit the missing methods.
- Fix: one hook class; guard + test in `finish_manifest.py`. Checked: all 9 calls from the patched classes into the mod
  resolve (javap on BML's prepared replacements; the same script reports 4 missing for 0.3.0), needed members are public
  there, tool tests + Java test, PREPARE_OK with all mods. NOT run in Bitwig.
- User test of 0.3.1-dev.1 (2026-11-29): all working.

### Name check 0.3.1-dev.1, all platforms (2026-11-29)
- macOS maps from the installed BML 0.36.0-dev.17; for Windows/Linux only `map.json` and
  `remap/macos-6.1.4__<platform>-*.tsv.gz` fetched from the dev.17 release ZIPs (HTTP ranges), hashes found in `map.json`.
- `tools/check_uses.py` (84 names): `AJH.Z1C` (`nhI`, mark as modified) missing on macOS 6.0-6.1.1 and on Windows/Linux
  6.0 + 6.0.11; OK everywhere else. UNRESOLVED fields/classes checked by hand: present in all packs.


## Mod: master-strip (master track's mixer channel always at the right edge) – 0.6.1-dev.1 (user test 6.1.7 macOS: all good), released
- Wish (2026-11-29): like REAPER's master track: the master channel permanently at the far right, over the full height.
- Findings (6.1.7): a mixer panel `bai` = [row[track columns `zzi` (`bEy`), master column `Gak` (`bEk`: effects + master)],
  scroll bar row]. `aCZ.H_()` builds a window: toolbar, `alC.sCA(aCZ)` (profile's main content), bottom bar.
  Every track list adds effect tracks with `bCg.beI(cxg)` in `bCf.Gef(uVN,aZD)`.
- Implementation (2 hooks): REPLACE_CALL `alC.sCA` -> [content, second `bai` (project group `fLj.GwM()`, layout node =
  the Mix mode's `alj`, so the sections follow that mixer)]; track columns and scroll bar row hidden after building;
  REPLACE_CALL `bCg.beI(cxg)` adds no effect tracks in that panel.
- PITFALL: patching `bai.Gef` itself (ENTRY / REPLACE_CALL) gives `ClassFormatError: StackMapTable ... bad offset for
  Uninitialized` in BML 0.36.0-dev.13's deep verify -> change the finished widgets instead.
- Checks: build + round trip OK, names OK macOS 6.0-6.1.7, offline check on a COPY of BML with the enabled mods and this
  repo's mods PREPARE_OK. NOT run in Bitwig.
- Found in the same check: pinned-tracks 0.2.0-dev.6 conflicts with compact-expanded-groups (both REPLACE_CALL
  `aZD.XzC()` in `aZD.beI(ijY,OUi)`): BML refuses to prepare with both enabled.
- Open (only in Bitwig): the strip appears with usable width and full height; effect tracks really gone (also the column's
  header list `bAI`); sections follow the Mix mixer; other display profiles; no side effects of a second mixer (selection,
  drag and drop, controller "show in mixer"); toggle to hide it.

### 0.2.0-dev.1 (wish: on/off only by an icon in the bottom bar; icon "C" = fader above an M)
- Third hook: REPLACE_CALL `alC.Gef(aCZ)` in `aCZ.frp()` (right icon group of the bottom bar) -> [button, group].
  Button set up like mixer-hide's eye; lit = shown. State is shared by all windows, starts shown, not saved.
- Icon served by Actions and Menus: a menu-only action with an always-false `visibleWhen` (never reachable) only
  registers `bml-mod-icons/master-strip/master_strip.svg`. So the mod now needs the framework.
- Checks: build + round trip, names macOS 6.0-6.1.7, offline check on a BML copy PREPARE_OK (without pinned-tracks).

### 0.3.0-dev.1 (user test of 0.2.0: strip shows every track; icon sits higher than Bitwig's)
- Correction: `bai.zzi` is NOT the scrolling track area. The tracks are in the lists next to it (`bCf`, main tracks
  added by `bCh.beI(cxg)` in `bCf.Gef`). Now skipped like the effect tracks; the lists' "add track" area `wLf` is
  hidden after building and after `bCf.fBD()` (which shows it again). 5 hooks.
- Icon: row built like Bitwig's bar groups (`dXL.fpX()` + `unz(0.5f)` = vertically centred), glyph 13 px high (was 17).
- Checks: build, round trip, names macOS 6.0-6.1.7, offline check PREPARE_OK. NOT run in Bitwig.

### 0.4.0-dev.1 (wish: tall fader like REAPER, no clip slot blocks in the master channel)
- Mixer strip layout `bEG`: vertical slots with weights; BBg slot = clip launcher (condition `bai.raV()` AND `cov`),
  Bqk slot = big meters (`bai.ERa()` AND NOT clip), `gNZ` = volume section (weight 2, height `bai.wBT()` =
  nFU(120/160, 480): Bitwig caps the fader at 480 px).
- In the strip only: `raV`/`ERa` rebound to `new m32()` (always no), `panel.Gak.gNZ` gets a height rule without upper
  limit. The main mixer and its saved settings are untouched.
- Checks: build, round trip, names macOS 6.0-6.1.7, offline check PREPARE_OK, field access checked in the prepared
  classes. NOT run in Bitwig: whether the fader and meter really stretch past 480 px.

### 0.5.0-dev.1 (user test of 0.4.0: fader still small; wish: drag it taller, wider channel)
- Layout facts (probed): the float in `dXL.beI(widget, f)` / `dXK.beI(widget, f)` is the child's share of free height
  (0 = stays at min), capped at its max. `drZ` size groups combine members' rules (max of mins, MIN of maxes):
  `bai.wtb()` ties the volume section to the hidden side's one (`bEC`, max 360, Bitwig's `fader_height` resizer).
- Strip: WRAP_RETURN `bEl.iMb()` puts the volume section in a `dYU` (TOP edge, 8 px grip); after building it leaves
  the `wtb` group, gets weight 100 and a height rule (default 520, dragged value, shrinks with the window; content
  max open so the drag isn't clamped). Height shared by all windows, not saved.
- Width: REPLACE_CALL on the static `bxe.beI(widget, track, edge, width)` -> in the strip no per-track resizer,
  cell width 170.
- Checks: Java test, `sh tools/probe-master.sh` (heights with Bitwig's classes), build, names macOS 6.0-6.1.7, offline.
  NOT run in Bitwig: real drag, whether meter/fader and pan stretch with height and width.

### 0.6.0-dev.1 (wish: wider metering that goes with the master fader)
- Volume cell: `bAS` -> `bEQ` = [value display, divider, `arA`]; `arA` holds `arD` (fader band, at most 32 px, filled
  up to the level) with the scale+meter `awB`; channel bars `aFL` share the width `awB.zzi()`, set once by
  `awB.MgQ(13)` in `arD.Gef(VPu,MMx,Z,Pb1)`.
- REPLACE_CALL there: 40 for the strip. Checks: build, names, offline. NOT run in Bitwig.

### 0.6.1-dev.1 + name check all platforms (2026-11-29)
- BUG found by checking the UNRESOLVED names: `bai.wtb()` has no row in BML's macOS 6.1.7 map, so the translated mod
  kept the 6.1.7 name: fine on 6.1.7, `NoSuchMethodError` (no strip) elsewhere. `check_uses.py` reports USES_OK anyway,
  because unresolved names aren't in uses.tsv -> ALWAYS check every UNRESOLVED method against the map packs.
- Fix: no getter. REPLACE_CALL on the 5th `drZ.beI(dwF)` in `bEG.beI(uVN,bai,bEJ,Z)` (the volume section's): the strip's
  section never joins the size group. 9 hooks.
- Checks: Java test, probe-master, build, offline PREPARE_OK. Names OK on macOS 6.0-6.1.7 and Windows/Linux 6.0-6.1.7
  (maps of BML 0.36.0-dev.17; Windows/Linux packs reused from the earlier download, hashes found in each map.json);
  all remaining UNRESOLVED fields/classes present in all packs.

## Mod: listen-bus (removed; replaced by bypass-master-effects, source never committed, folder deleted on 2026-11-30) (one button: master through a "Listen Bus" effect track) – 0.2.0-dev.1 (menu row NOT tested; 0.1.0-dev.2 routing reported working)
- Wish (2026-11-29): a listen bus like Studio One; monitoring plug-ins stay out of the export. Way A: Bitwig's own routing
  (way B, if A fails: switch master plug-ins off during export).
- Routing API (6.1.7, read only): track channel `PiT` (`GJy.np2()` = master, `GJy.iUU()` = effect tracks,
  `GJy.beI(-1, (Eoh) null)` = Create Effect Track). Output chooser `PiT.kWU()` (`uZU`: `mEL()` current, `scr()` = No output,
  copy with `beI(sUG|yC3|nGe)` from `BMm.mEL()` / `GxL.jTT()` / `kLL.mEL()`, else `BBg(yHf.VNw())`). Input chooser
  `PiT.qa()` (`jN`: `beI(wtA)`, `BZt()`, `scr()`). `PiT.t1i()` = post-fader source, `JVj()` = pre, `xx()` = "to this track".
  Monitor `PiT.beI(fS)`: `fS.beI` OFF, `Gef` AUTO, `sCA` ON.
- PITFALL: `jN.beI(master.t1i())` without the `(wtA)` cast picks the protected raw setter `beI(SMn)`.
- Button: ENTRY + WRAP_RETURN on `alC.Gef(aCZ)` = right icon group of the bottom bar (`aCZ.frp()` is the WHOLE bar;
  master-strip replaces the call to `alC.Gef` there, so its button sits left of ours).
- Checks: Java test, build + round trip, names macOS 6.0-6.1.7 OK (fields `fS.Gef/sCA`, `Xyf.beI` unresolved by the tool,
  rows present in all macOS packs). Offline check on a COPY of BML 0.36.0-dev.17 with the 57 enabled mods + listen-bus:
  PREPARE_OK. Windows/Linux names not checked.
- Open (only in Bitwig): button and icon appear; routing as intended (Studio / hardware output copied); effect track accepts
  "Master (Post)"; no double sound or feedback; EXPORT of Project Master without the bus plug-ins (also with the master
  on "No output"); Undo/Redo; second window / project switch (button light); channel next to the master (not built).

### 0.1.0-dev.2 (user test of dev.1: button at the far left; the first click CRASHED Bitwig)
- Log: `PiT.qa()` is null on an effect track -> NPE. The track's audio input chooser is `PiT.kT()` (controller API
  `sourceSelector`); `qa()` is a device's input. Supersedes `qa()` above.
- The crash itself: `CmH.cov()` (undo) called from the click -> fatal "beginChanges was called indicating an instantaneous
  change but the change was not completed ... Undo Listen Bus On". NEVER use `cov()` there: restore by hand and close the
  step. (track-height-lock and pinned-tracks call `cov()` in their error paths: same risk, unchanged.)
- Seen in the log: creating the track, copying the master's output and "No output" ran before the NPE.

### 0.2.0-dev.1 (user test of dev.2: works; wish: no icon, a menu row next to Add Group/FX/Audio Track instead)
- Headphones button, icon and the dependency on Actions and Menus removed (its rows only go to the bottom of a menu).
- The four "Add ... Track" rows (`aCZ.wGt/Heb/iMb/PJ3`) are added with `dMt.beI(dwF, dom)` in `aZJ.beI(dMt,DD,eqw)`
  (arranger), `bBY.beI(dMt,DD,eqw)` (add-track area) and `bnG.beI(dMt,dwF,bju,yAn)` (track menu, "Add Track").
  ENTRY notes the project, REPLACE_CALL on the 4th such call adds our row (`dMt.beI(String, Runnable)`) after it.

## Mod: bypass-master-effects (Export Audio option) – 0.1.0-dev.2, released
- User test (6.1.7 macOS): option and spacing good. Log: an export switched 3 master devices off before
  `BounceTask.doStartAfterRealtime()` and on again after `clearBypassTracksAfterRendering()`. Cancel/failure untested.
- Name check 0.1.0-dev.2 (2026-11-29, BML 0.36.0-dev.17 maps; Windows/Linux packs from the earlier download, hashes
  found in each map.json): 30 names OK on macOS 6.0-6.1.7 and Windows/Linux 6.0-6.1.7, nothing UNRESOLVED.
- Wish (2026-11-29): export through a clean master chain. The user had listen-bus removed (source folder deleted on 2026-11-30).
- PITFALL: the 15th `dXL.IvP` in `cKJ.Gef(bMt)` ("Open target folder", Bitwig's last option) is replaced by
  `stem-export-bus-fx` (it adds "Stems include group, return and master effects") -> preparation stops.
- 0.1.0-dev.1 appended the checkbox BEFORE_RETURN, i.e. after the column's closing 10 px gap (user: bigger spacing).
  0.1.0-dev.2: REPLACE_CALL on the 4th `dXL.sCA(J)` (that gap) adds the checkbox right before it.
- PITFALL: `stem-export-bus-fx` also replaces `lKW.Gef(rll)` in `CmH.Gef` and starts its own task per stem
  (subclass of `lKW`). So: ENTRY on `CmH.Gef` takes the request, ENTRY on `Arq.Gef(rll)` switches off per `lKW`.
- Export window `cKJ`: built in `Gef(bMt)`, OK ends in `beI(List,String[])` ->
  `bMt.beI(..21 args)` -> `CmH.Gef(..)` creates the task `lKW` (extends `Arq`) and starts it with `Gef(rll)`.
  Every end of a task goes through `Arq.beI(boolean, String)` (read from the code, cancel included).
- Checkbox `dAW.PJ3(label)` (toggles itself, state `mm2()`). Master devices `PiT.YQe().IvP()`, power switch
  `sgH.GAx()` (`EF1`: `dvk()` / `Gef(boolean)`), the same value the controller API's `Device.getEnabled()` wraps.
- Checks: build + round trip, names macOS 6.0-6.1.7, offline check on a BML copy PREPARE_OK.
- Open (only in Bitwig): the option appears; the switches take effect BEFORE rendering starts; switched on again after
  finish, cancel and error; no crash from changing the document at those moments; plug-in latency/tails.

## Mod: new-track-output (new audio/instrument tracks get a chosen track as output)

### Findings (Bitwig 6.1.7, read only)
- Route a track to a track: `PiT.kWU().BBg(target.xx())` (`kWU` = output chooser `uZU`, `xx` = the channel as destination
  `vE`); same call as `ApiDawProjectImporter`. Group as target: its master `GJy.smz()`.
- Track factories: `GJy.Gef(fV)` and `GJy.sCA(fV)` (`fV.beI` instrument, `fV.Gef` audio; effect tracks use `sCA` too).
  "Add Empty Instrument/Audio Track" = `GJy.xw3()` / `GJy.rCI()`: factory, undo bracket, `beI(sJU)` -> `GJy.beI(sJU,int)`.
  Effect tracks are inserted via `beI(PiT,int)`, so a hook on `GJy.beI(sJU,int)` never sees them.

### Implementation (0.1.0-dev.1)
- `new-track-made`, `new-track-made-attached` (WRAP_RETURN on the factories) remember the new `PiT`;
  `new-track-inserted` (BEFORE_RETURN on `GJy.beI(sJU,int)`) sets the output if the parent is the top level and a track
  is tagged `#newtracks`. Menu rows via the framework "Actions and Menus".
- Checked: `sh tools/test-java.sh new-track-output`, build (3 hooks, round trip), name check macOS/Windows/Linux.
- Not checked at that time: offline prepare, anything inside Bitwig. Open: whether Bitwig sets the default output again after
  inserting (would undo ours), whether the change lands in the creating undo step, drag-and-drop creation.

### Pre-Master (0.2.0-dev.1)
- "Add Pre-Master": effect track via `GJy.beI(-1, null)`, title, `#premaster` + `#newtracks`; every channel whose
  output is the master (`kWU().mEL() == top.smz().xx()`, the default test Bitwig uses in `uZU.nhI()`) is sent to it.
- `effect-track-before-premaster`: REPLACE_CALL in `GJy.beI(int,Eoh)` on `beI(PiT,int)`;
  `group-track-to-premaster`: REPLACE_CALL in `GJy.Gef(int,Eoh)` on `beI(sJU,int)`.
- Menu row: REPLACE_CALL on `dMt.beI(dwF,dom)` call 3 in `aZJ` / `bnG`, call 5 in `bBY` (calls there: 1 other row,
  2 instrument, 3 audio, 4 effect, 5 group). The removed mod listen-bus replaced call 4 in all three, so call 4 was left free; in
  `bBY` the row sits after the effect row, not after the group row as the new-track-output README says.
- Build: 11 hooks, round trip OK, name check OK (macOS, Windows, Linux 6.0–6.1.7).
- User test 2026-11-30 (6.1.7, macOS): works (log: Pre-Master added, tracks sent, 0 refused; new tracks redirected).
  Not reported: grouping tracks that go to the Pre-Master.

## Removed: zoom-to-clips
- Removed on 2026-12-05 at the user's request (never released). Source and findings are in commit 15a5a30.

### Drops, copies, imports (new-track-output 0.3.0-dev.1)
- Wish: audio dropped into the arranger (from anywhere) gets the Pre-Master as output. Not traced to the end: a file drop
  runs `HX1` (an `Ofg` clipboard operation) -> `zlu` imports it into a scratch project -> the track arrives in the real
  project as a clone, so the factory hooks never see it. All insertions end in `GJy.beI(sJU,int)` (callers: `aIM`,
  `GJy`, `wDt.beI(sJU)`), also copy, paste and duplicate; project loading does not use it (as track-spacer assumes).
- Hook `new-track-arriving` (ENTRY on `GJy.beI(sJU,int)`): the first time per project all tracks already there are
  noted as known (weak maps); an unknown `PiT` is an arrival (copy, paste, duplicate, import), moves are not.
  `new-track-inserted` redirects an arrival only if its output is the master (`top.smz().xx()`), a fresh factory track
  always. Side effect: a duplicate of a track that goes to the master also goes to the target. Logged as
  "copied or imported track ..." / "keeps its output (master|other)" to tell what a real drop does.
- User test of the first version (2026-12-06, log): both drops (browser loop, Rolling Sampler audio) were seen as
  arrivals but "keeps its output (other)": at insertion the output is not yet the master. Reason (`uZU.beI(CmH)`,
  `uZU.upb`): a track from another project gets its output cleared on attach (`fm_()` != this project) and is linked
  to this project's destination later (`uZU.DIi`, deferred `Anf(Runnable)`); a set at insertion time would be undone.
- Fix: `LaterRedirect` (frame clock `dsB.Gef(doe)` as in zoom-toggle) waits until the output is linked
  (`mEL() != null`, `fm_()` of this project; at most 90 frames), then `redirect(...)` runs the usual rule. The change
  is then an Undo step of its own ("Change Routing Destination"), after the drop. Untested in Bitwig.


### Groups (new-track-output 0.3.1-dev.1)
- Wish: a new group goes to the Pre-Master, grouped tracks to the group's master, a group inside a group to the master of the
  group above. "Group Tracks" runs `GJy.PJ3(List)` (6.1.7): `edx()` makes the group, `beI(sJU,int)` inserts it (call 1),
  `MgQ(List,int,boolean,Eoh)` (public final in `wDt`, call 1) moves the tracks in. Bitwig keeps their outputs.
- Hooks (14 now): `grouping-group-to-premaster` (REPLACE_CALL on the insert; shared helper with `group-track-to-premaster`:
  top level -> Pre-Master, else -> master of the parent group), `grouping-tracks-to-group-master` (REPLACE_CALL on `MgQ`: Bitwig's
  move, then every track's channel, or a group's master, is sent to the new group's master; unconditional, also own outputs).
- First user test used the old install by mistake (the BML `mods/` folder still held 0.3.0); with the right one: works (6.1.10 macOS).
  Undo is not checked in detail.

## Mod: meter-colors (own meter colours and dB borders)

- Findings (6.1.7 names, same code in 6.1.10): `aFL.beI(aFL, ofb, muted, clipping)` builds the gradient of one meter
  channel at every repaint; position = `1 - aFL.sCA(amplitude)`. Bitwig's blends: -16 and -20 dB (+- 0.07).
  Calls 7-15 of `ofb.beI(double, SZB)` are the stops of the unmuted, unclipped meter.
- 0.2.0-dev.1: all 9 stops replaced; colours, borders, blend under Settings > Mods. Test `MeterModelTest`.
  `UNRESOLVED iok.<init>(FFF)V` in the build is the colour constructor (checked in 6.1.10: present).
  2026-12-13: user confirmed it works in Bitwig 6.1.10 (macOS). Offline check not run.
