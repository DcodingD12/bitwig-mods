# Arranger: Pinned Tracks

Like Cubase's **Divide Track List**: pinned tracks stay in a fixed area at the top of the arranger,
right below the ruler. The other tracks scroll below it as usual. A thin line and a 20 px gap separate the two areas.
The pinned area scrolls on its own and can be made taller or smaller by dragging its lower edge.

Needs **Framework: Actions and Menus** (`action-menu-composition-framework`) to be enabled too.

## How to pin a track

- Right-click a track header in the arranger and choose **Pin to Top**. Several selected tracks are pinned at once.
  This adds `#pin` to the end of the track's comment.
- To unpin, right-click it (in the pinned area) and choose **Unpin**. This removes `#pin`; the rest of the comment stays as it was.
- Both are one undo step each (Cmd+Z unpins/pins again).
- You can also pin by hand: type `#pin` into the track's comment (inspector or mixer). `#pinned` doesn't count.

The pin is stored with the project, because the comment is. Without the mod the project opens as usual
(the tracks are just in their normal place, `#pin` stays in the comment).

## What it looks like

- Order from the top: ruler, Global row (tempo/markers, as before), **pinned tracks**, a 2 px line, a 20 px gap,
  scrolling tracks. Line and gap run through all columns (headers, clip launcher, timeline) at the same height.
- Pinned tracks keep their order from the project. They don't move when you scroll up or down, in every
  column of the arranger: track headers, the timeline with the clips, and the clip launcher (slots and
  controls) when it is shown in the arranger. Scrolling and zooming in time works for both areas together.
- The pinned tracks are Bitwig's normal track rows: edit clips, mute/solo/arm, select, resize, automation lanes.
- The line has the colour of the timeline's bar lines on the track lanes (taken from Bitwig's theme and
  grid contrast setting when the arranger is shown); the gap has the colour of the empty track area (theme "Grey 1").
  Both are only there while at least one pinned track is shown. The sizes are constants in the source
  (`DIVIDER_PX`, `GAP_PX` in `PinnedTracksHooks.java`).
- A pinned track is not shown a second time in the scrolling area (also not as empty clip launcher slots).

## Size and scrolling of the pinned area

- **Own scrolling:** the pinned area has its own vertical scroll position, independent of the tracks below.
  The mouse wheel over the pinned area scrolls the pinned tracks, over the lower area the lower tracks.
  All columns (headers, clip launcher, timeline) scroll together. At the right edge the pinned area has its own
  scroll bar and the arranger's own scroll bar runs along the lower area only. Like Bitwig's, each bar shows only when
  its area has something to scroll (pinned area smaller than its tracks). Without pinned tracks the arranger's scroll
  bar looks as before.
- **Height:** at first the area is exactly as tall as its pinned tracks (+ line and gap) and grows/shrinks when you
  pin or unpin. **Drag the line or the 20 px gap** below the pinned tracks to set a height yourself (dragging just
  above the line, on the last track's lower edge, still resizes that track, as in Bitwig):
  - smaller than the tracks: the pinned tracks scroll inside the area,
  - taller than the tracks: empty space below them (track heights don't change).
  It can't get smaller than about 34 px.
- **How long the height is kept:** per project while Bitwig runs (also when the arranger is rebuilt, e.g. after
  switching the display profile). It is not saved in the project; after restarting Bitwig the area starts at its
  natural height again.

## Drag tracks into the pinned area

- Drag a track (or several selected tracks) into the **empty space, the line or the gap** of the pinned area:
  they move right after the last pinned track and get pinned (`#pin`).
- Dropping a track **between pinned tracks** also pins it, at that position.
- Moving and pinning are two undo steps (Bitwig's move, then "Pin to Top"): Cmd+Z twice undoes both.
- Exactly the tracks you drag get pinned (taken from Bitwig's own drag data, not from the selection).
  Only top-level tracks can be pinned (a track dragged out of a group lands at the top level first).
  Dropping clips, devices or files doesn't pin anything.

## Drag tracks out of the pinned area

- Drag a pinned track (or several) into the **lower area** (onto other tracks, the empty space below them or the
  "+" area): it lands where you drop it and gets unpinned (`#pin` removed, also a hand-written one).
- Moving and unpinning are two undo steps (Bitwig's move, then "Unpin"): Cmd+Z twice puts it back and pins it again.
- Only the dragged tracks are unpinned. Dragging inside the lower area never changes any pin; reordering inside the
  pinned area never unpins. Cancelling a drag (Esc, or dropping where nothing can go) changes nothing.

## Reordering

- Drag a pinned track header up or down **inside the pinned area** to change the order of the pinned tracks.
  This changes the track order of the project, as dragging always does in Bitwig. Bitwig's orange insertion line
  shows where the track will go, also in the pinned area (and under the last pinned track when you drop into the
  empty space).
- Dragging a pinned track into the lower area unpins it (see below).
- If dragging over the pinned area ever fails, the drop is ignored (and noted in Bitwig's log) instead of
  crashing Bitwig (0.1.0-dev.2 crashed there in projects with effect tracks; fixed in 0.1.0-dev.3).

## Which tracks

Only tracks and group tracks at the **top level** of the project. Pinning a group pins the whole group
with its tracks. Tracks inside a group, effect tracks and the master track can't be pinned
(the menu entry isn't shown for them).

## Bitwig versions

Written against Bitwig 6.1.4 names (macOS), like the other mods in this repository, so BML's map packs
translate it to other versions. Checked offline (names only):

| Bitwig | macOS | Windows | Linux |
|---|---|---|---|
| 6.0, 6.0.11, 6.1, 6.1.1, 6.1.2, 6.1.3 | not available | not available | not available |
| 6.1.4 | reference build | not rechecked for 0.2.0 | not rechecked for 0.2.0 |
| 6.1.7 | name check passed | not rechecked for 0.2.0 | not rechecked for 0.2.0 |

The name check only shows that every Bitwig name the mod uses exists in that version.
**Not available** means that a name the mod needs doesn't exist in that version (here: the switch for
the effect track section of a track list).
**Not tested in Bitwig on Windows or Linux.** 0.2.0 uses new Bitwig names; the Windows/Linux map packs used for the
earlier check are not on this machine, so only macOS was checked again.

With **Zoom Toggle**, use version 0.3.1-dev.1 or newer (older versions could pick the pinned list instead of the scrolling one).

## Known limits (prototype, used on Bitwig 6.1.7 / macOS)

- Once you dragged the edge, the height stays fixed for that project until Bitwig restarts (no "back to natural
  height" command yet).
- Duplicating a pinned track copies the comment, so the copy is pinned too.
- Bitwig builds every track row twice (once per area, one of them hidden). Very large projects may feel slower.
- Changing the theme or the grid contrast setting changes the divider colour only after the arranger is
  rebuilt (e.g. switch the project or the display profile).
- Shortcuts that scroll to a track (e.g. after creating one) scroll the lower area; a pinned track is always visible anyway.
- Clip launcher in the arranger: the pinned tracks' clip slots are a second slot grid that scrolls through the
  scenes together with Bitwig's, but isn't the one Bitwig's scene handling knows about. Launching clips should work;
  scene-wide actions (e.g. keyboard navigation through slots, scene highlighting) may not reach pinned tracks.
- The clip launcher in the Mix view is not changed (only the arranger).
- Menu-only (no shortcut, not in the Commander).
