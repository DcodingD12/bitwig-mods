# Arranger: Output for New Tracks

New audio and instrument tracks are automatically routed to a track of your choice.
It changes your routing: try it on a copy of a project first.

Needs the mod **Framework: Actions and Menus**, enabled.

## Use
- **Pre-Master:** right-click in the arranger > **Add Pre-Master**. Creates an effect track in front of the master
  and sends new tracks, and everything that went to the master, to it.
- **Own target:** right-click an audio, group or effect track > **Send New Tracks Here** (or **Stop Sending…**).

## Good to know
- Stored as `#premaster` / `#newtracks` in the track comment. Each click is one Undo step.
- Audio dropped into the arranger (browser, Finder, plug-ins) and pasted or duplicated tracks that would go to the
  master also go to the target, as an Undo step of its own after the drop. Tracks with an output of their own,
  moved tracks and tracks inside a group keep it (except when you group them, see above).
- **Groups** (with a Pre-Master): a new group goes to the Pre-Master. When you group tracks (Cmd+G), the tracks go to
  the new group's master. A new group inside a group goes to the master of the group above.
- Keep sends to the Pre-Master at zero, or you hear tracks twice.
- Effect tracks made by duplicating or dropping a device may end up behind the Pre-Master.

## Bitwig versions

Tested on 6.1.10 (macOS). Name check only (not tested in Bitwig): macOS 6.0 – 6.1.10, Windows and Linux 6.0 – 6.1.7.
