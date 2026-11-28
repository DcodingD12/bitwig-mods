# Arranger: Zoom Toggle (prototype)

Needs **Framework: Actions and Menus** to be enabled too.

In Settings > Shortcuts search for **Zoom to Fit Selection (Toggle)** and give it a key (e.g. Z).

- First press: hides the clip launcher (if it is shown), zooms the time axis so the selected clip(s) fill the
  width (Bitwig's own zoom to selection, applied after the launcher is gone) and makes the track(s) of the selected clip(s) as tall as the visible
  arranger (several tracks share that height). The size follows your window: small window, smaller track; big
  window, bigger track; never higher than the visible area. Other tracks are not touched. With no clip selected (e.g. only a track, after a click into empty space) the key does nothing.
- While zoomed: select a clip on another track and the tall track follows: the track of the selected clip
  is fitted to the arranger, the previous one goes back down (several clips selected: all their tracks become tall).
  Selecting only a track (track header, empty part of a track row) or clicking into empty space changes
  nothing: the tall track stays tall. Selecting other clips also fits the width to them.
- Second press: zooms back, lowers the tall track again (the one that is tall at that moment, even if
  something else is selected now) and shows the clip launcher again (only if this mod hid it).

Why the launcher is hidden: the clip launcher and the arranger share their rows, so a taller track would
make the launcher row tall as well.

Works in the **arranger only**; with the focus elsewhere (e.g. the clip editor) the key does nothing.

Known limits:
- The height changes in Bitwig's steps of 20 pixels, so the track can be up to 19 pixels lower than the area.
  Bitwig's own maximum track height also applies on very large screens.
- Resizing the window while zoomed does not adjust the track by itself: click a clip, or press the key twice.
- If the selected clips can't be read, the first press falls back to Bitwig's own step on the selected tracks.
- If following fails, it switches itself off until the next first press, and the key behaves as before.

## Bitwig versions

Written against Bitwig 6.1.4 names (macOS), like the other mods in this repository, so BML's map packs
translate it to other versions. Checked offline (names only):

| Bitwig | macOS | Windows | Linux |
|---|---|---|---|
| 6.0, 6.0.11, 6.1 | not available | not available | not available |
| 6.1.1, 6.1.2, 6.1.3 | name check passed | name check passed | name check passed |
| 6.1.4 | reference build | name check passed | name check passed |
| 6.1.7 | tested in Bitwig | name check passed | name check passed |

The name check only shows that every Bitwig name the mod uses exists in that version.
**Not available** means that a name the mod needs doesn't exist in that version.
**Not tested in Bitwig on Windows or Linux.**

It is a pre-release that works in daily use on Bitwig 6.1.7 (macOS), but expect rough edges.
