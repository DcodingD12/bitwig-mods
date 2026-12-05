# Arranger: Track Spacer

Adds a gap above or below tracks in the arranger, like REAPER's track spacers. No extra track is created.

Needs the mod **Framework: Actions and Menus**, enabled.

## Use
Right-click a track (also groups, effect tracks and the master) > **Insert Spacer Before / After Tracks** or
**Remove Spacer**.

## Good to know
- Stored as `#spacer-before` / `#spacer-after` in the track comment (16 px; own size: `#spacer-before=30`).
- Not part of Undo; save to keep it.
- Copies of a track get no gap.

## Bitwig versions

Tested on 6.1.7 (macOS). Name check only (not tested in Bitwig): macOS 6.1.2 – 6.1.10, Windows and Linux 6.1 – 6.1.7.
