# Arranger: Zoom Toggle (prototype)

Needs **Framework: Actions and Menus** to be enabled too.

In Settings > Shortcuts search for **Zoom to Fit Selection (Toggle)** and give it a key (e.g. Z).

- First press (a clip is selected): hides the clip launcher (if it is shown) and zooms the selected clip(s) to the
  **full width** and **half the height** of the visible arranger. With no clip selected the key does nothing.
- Only the clip lane gets taller; automation lanes are never zoomed. If your last mouse click was in an automation
  lane, the key does nothing (also while zoomed: click the clip first, then press the key).
- While zoomed: select another clip and the zoom follows it; the previous track goes back down.
- The zoom follows the size of the arranger window: it is measured at every key press, so a small screen gets a
  smaller zoom and a large one a larger zoom.
- Second press: restores the track height and the view and shows the clip launcher again (if this mod hid it).

Why the launcher is hidden: the clip launcher and the arranger share their rows, so a taller track would
make the launcher row tall as well.

Works in the **arranger only**; with the focus elsewhere (e.g. the clip editor) the key does nothing.

Known limits:
- The height changes in Bitwig's steps of 20 pixels.
- Resizing the window while zoomed does not adjust the zoom by itself: click a clip, or press the key twice.

## Bitwig versions

Written against Bitwig 6.1.4 names (macOS), like the other mods in this repository, so BML's map packs
translate it to other versions. Checked offline (names only):

| Bitwig | macOS | Windows | Linux |
|---|---|---|---|
| 6.0 | not available | not available | not available |
| 6.0.11, 6.1, 6.1.1, 6.1.2, 6.1.3 | name check passed | name check passed | name check passed |
| 6.1.4 | reference build | name check passed | name check passed |
| 6.1.7 | tested in Bitwig | name check passed | name check passed |
| 6.1.10 | name check passed | not checked | not checked |

The name check only shows that every Bitwig name the mod uses exists in that version.
**Not available** means that a name the mod needs doesn't exist in that version.
**Not tested in Bitwig on Windows or Linux.**

It is a pre-release that works in daily use on Bitwig 6.1.7 (macOS), but expect rough edges.
