# Mixer: Hide Tracks

An **eye button** in the mixer's left icon column (above Bitwig's own section icons) hides tracks in the
mixer. The arranger is not changed, and the hidden tracks keep playing.

Needs **Framework: Actions and Menus** (`action-menu-composition-framework`) to be enabled too.

**Prototype (0.3.1-dev.1), tested on Bitwig 6.1.7 (macOS).** Not tested on Windows or Linux.

## The eye button

While at least one track of the project is hidden, the button is **orange** and shows a **crossed-out eye**.
Otherwise it shows a plain grey eye.

- Selected tracks that are visible: they are **hidden**.
- Only hidden tracks selected (right after hiding, or selected in the arranger): they are **shown** again.
- No track selected: **all** hidden tracks are shown.

## Right-click menu on a track

**Hide in Mixer**, **Show in Mixer**, **Show in Mixer: All Hidden Tracks**.

## How it is stored

`#mixhide` in the track comment, saved with the project. **Not part of Undo:** only the eye and the menu hide
or show tracks. Cmd+Z / Redo of other steps never changes it. Typing the tag by hand works too (Undo leaves
the tag as it is). Without the mod the project opens as usual.

## Limits

- The master track can't be hidden.
- Hiding a group hides the tracks inside it as well.
- The crossed-out icon relies on how Actions and Menus 0.8.0 serves a mod's icons.
- Duplicating a hidden track copies the comment, so the copy is hidden too.

## Bitwig versions

Written against Bitwig 6.1.4 names (macOS), like the other mods in this repository, so BML's map packs
translate it to other versions. Checked offline (names only):

| Bitwig | macOS | Windows | Linux |
|---|---|---|---|
| 6.0, 6.0.11 | not available | not available | not available |
| 6.1, 6.1.1 | not available | name check passed | name check passed |
| 6.1.2, 6.1.3 | name check passed | name check passed | name check passed |
| 6.1.4 | reference build | name check passed | name check passed |
| 6.1.7 | tested in Bitwig | name check passed | name check passed |
| 6.1.10 | name check passed | not checked | not checked |

The name check only shows that every Bitwig name the mod uses exists in that version.
**Not available** means that a name the mod needs doesn't exist in that version (here: the call that marks the
project as changed).
Checked for 0.3.1-dev.1 with the map packs of BML 0.36.0-dev.17.
**Not tested in Bitwig on Windows or Linux.**
