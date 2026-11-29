# Mixer: Master Track Always Visible

Keeps the **master track's mixer channel** at the right edge of the Bitwig window, from the toolbar down to
the bottom bar, in every view (like REAPER's master track). A button in the bottom bar switches it on and off.

Needs **Framework: Actions and Menus** (`action-menu-composition-framework`) to be enabled too (it serves the
button's icon).

**Prototype (0.6.1-dev.1).** 0.6.0 tested on Bitwig 6.1.7 (macOS): good. 0.6.1 changes how the fader height is
set free (needed for other Bitwig versions) and is not yet tested. Not tested on Windows or Linux.

## The button

Bottom bar, left of the icons on the right side: a fader above an "M". Orange = the master track is shown,
grey = hidden. Only this button switches it (no shortcut, no menu entry).

## The channel

- It is Bitwig's own mixer channel (a second mixer panel that only gets the master track).
- It shows the same sections (devices, sends, in/out, ...) as the Mix view's mixer, but never the clip launcher
  slots or the separate big meters. The normal mixer and its settings stay as they are.
- The channel is 170 px wide, its level meter 40 px (Bitwig: 13).
- The volume section (record/solo/mute, pan, fader, meter) starts 520 px tall. **Drag the grip line above it**
  up or down to change the height. In a small window it shrinks.

## Limits

- Height and on/off are not saved: after a start of Bitwig the channel is shown at 520 px.
- Both apply to all windows. Display profiles without any mixer panel get no channel.
- The width can't be changed.
- Nothing is stored in the project.

## Bitwig versions

Written against Bitwig 6.1.4 names (macOS), like the other mods in this repository, so BML's map packs
translate it to other versions. Checked offline (names only):

| Bitwig | macOS | Windows | Linux |
|---|---|---|---|
| 6.0, 6.0.11, 6.1, 6.1.1, 6.1.2, 6.1.3 | name check passed | name check passed | name check passed |
| 6.1.4 | reference build | name check passed | name check passed |
| 6.1.7 | tested in Bitwig (0.6.0) | name check passed | name check passed |

The name check only shows that every Bitwig name the mod uses exists in that version.
Checked for 0.6.1-dev.1 with the map packs of BML 0.36.0-dev.17.
**Not tested in Bitwig on Windows or Linux.**

It is a pre-release; expect rough edges.
