# Arranger: Pinned Tracks

Like Cubase's *Divide Track List*: pinned tracks stay at the top of the arranger, the others scroll below.

Needs the mod **Framework: Actions and Menus**, enabled.

## Use
- Right-click a track > **Pin to Top** / **Unpin**, or drag tracks into or out of the pinned area.
- Drag inside the pinned area to reorder.
- Drag the line or gap below the pinned tracks to resize the area. It scrolls on its own.

## Good to know
- Stored as `#pin` in the track comment. Undoable (drag and pin are two steps).
- Top-level tracks and groups only; no effect or master tracks.
- The area's height is not saved.
- Scene-wide clip launcher actions may not reach pinned tracks.
- Very large projects may feel slower.
- With *Zoom Toggle*, use 0.3.1 or newer.

## Bitwig versions

Used on 6.1.7 (macOS). Name check only (not tested in Bitwig): macOS 6.1.4, 6.1.7, 6.1.10, Windows and Linux 6.1.4 and 6.1.7.
