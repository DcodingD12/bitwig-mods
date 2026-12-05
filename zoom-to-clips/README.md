# Arranger: Zoom to All Clips (prototype)

Needs **Framework: Actions and Menus** to be enabled too.

In Settings > Shortcuts search for **Zoom to All Clips** (category Arranger) and give it a key (e.g. T).
The mod doesn't assign a key by itself.

- Press the key: the arranger zooms and scrolls so everything from **bar 1 to the end of the last clip** fills
  the width: a small gap on the left and a bit more room on the right (about 6 % of the width).
- "Last clip" means the arranger clip that ends last on **any** track: also inside groups (open or closed),
  on effect tracks and on tracks scrolled out of view. Muted clips count.
- Clip launcher clips and automation don't count. The loop region and the selection don't matter.
- Only the time axis changes. Track heights, clips, the loop, the selection and playback stay as they are.
- With no arranger clip in the project the key does nothing.
- If the focus is somewhere else (e.g. the detail editor), the shown arranger is zoomed anyway.
- No way back built in: zoom as usual, or use Bitwig's own zoom shortcuts.

How it works: the mod reads the end of every clip on every track's arranger timeline, takes the latest
one and hands the range from bar 1 to there to Bitwig's own "zoom to range" on the arranger's time axis
(the same one Bitwig's "zoom to selection" uses), with a little extra room on the right.

Known limits:
- Very short or very long projects stop at Bitwig's zoom limits (as with Bitwig's own zoom to selection).
- Not tested in Bitwig yet.

## Bitwig versions

Written against Bitwig 6.1.4 names (macOS), like the other mods in this repository, so BML's map packs
translate it to other versions. Checked offline (names only):

| Bitwig | macOS | Windows | Linux |
|---|---|---|---|
| 6.0, 6.0.11, 6.1, 6.1.1, 6.1.2, 6.1.3 | name check passed | name check passed | name check passed |
| 6.1.4 | reference build | name check passed | name check passed |
| 6.1.7 | name check passed | name check passed | name check passed |
| 6.1.10 | name check passed (checked against the installed Bitwig) | not checked | not checked |

The name check only shows that every Bitwig name the mod uses exists in that version.
**Not tested in Bitwig yet**, on any platform.

It is a pre-release, expect rough edges.
