# Bitwig Mods

Small workflow mods for [Bitwig Studio](https://www.bitwig.com/) that run on [**Patch Bay**](https://github.com/shaboogen-dev/Patchbay) (BML, the Bitwig Mod Loader). By Silent Orbit.

| Mod | What it does |
|---|---|
| [**Track Height Lock**](track-height-lock/README.md) | Lock the arranger height of chosen tracks so it can't be changed by accident. |
| [**Track Spacer**](track-spacer/README.md) | Add an empty gap above or below tracks (also effect tracks and the master track), like REAPER's "Insert spacer before/after tracks". No extra track is created. |
| [**Zoom Toggle**](zoom-toggle/README.md) | One key hides the clip launcher, zooms the selected clip to full width and half the arranger height; press again to go back. |
| [**Zoom to All Clips**](zoom-to-clips/README.md) | One key zooms and scrolls the arranger so bar 1 to the end of the last clip fills the width. |
| [**Timeline Wheel Zoom**](timeline-wheel-zoom/README.md) | Plain mouse wheel over the timeline ruler (arranger and detail editor / piano roll) zooms the time axis smoothly around the mouse. |
| [**Pinned Tracks**](pinned-tracks/README.md) | Like Cubase's "Divide Track List": pinned tracks stay fixed at the top of the arranger with their own scrolling and adjustable height, the rest scrolls below. Drag tracks in to pin, out to unpin. |
| [**Mixer: Hide Tracks**](mixer-hide/README.md) | An eye button in the mixer hides the selected tracks there; the arranger stays as it is. |
| [**Mixer: Master Track Always Visible**](master-strip/README.md) | The master track's mixer channel stays at the right edge of the window, with a tall resizable fader and an on/off button in the bottom bar. |
| [**Export: Bypass Master Effects**](bypass-master-effects/README.md) | An option in Export Audio switches the master track's devices off for the export and on again afterwards. |
| [**Output for New Tracks**](new-track-output/README.md) | "Add Pre-Master" puts an effect track in front of the master; new audio and instrument tracks are sent to it, or to any track you choose. |
| [**Knob Fine Wheel**](knob-fine-wheel/README.md) | Mouse wheel over a device knob, a plug-in parameter knob, a track volume fader or pan changes the value in small steps. |
| [**Browser Preview Volume**](browser-preview-volume/README.md) | Right-click the browser's preview volume slider and map it to a MIDI controller knob or fader, like a Bitwig mapping. |

All mods are **pre-releases** (`0.x-dev`), used on Bitwig 6.1.7 (macOS); Zoom to All Clips is new and not tested in Bitwig yet. On Windows and Linux they have not been tested in Bitwig; each mod's README has a table with the result of BML's name check per Bitwig version.

## Requirements

- Bitwig Studio **6.1.2 – 6.1.7** on **macOS**. **Bitwig 6.1.10:** BML's name check passes for all mods on macOS, but they have **not been tested in Bitwig 6.1.10 yet**; it needs a BML that knows this version (checked with 0.36.0-dev.17). Windows and Linux 6.1.10 are not checked.
- [Patch Bay](https://github.com/shaboogen-dev/Patchbay) with BML. The mods don't run without it.
- **Framework: Actions and Menus** (`action-menu-composition-framework`), enabled, for Track Height Lock, Track Spacer, Zoom Toggle, Zoom to All Clips, Pinned Tracks, Mixer: Hide Tracks, Mixer: Master Track Always Visible and Output for New Tracks. Timeline Wheel Zoom, Knob Fine Wheel, Browser Preview Volume and Export: Bypass Master Effects don't need it.
- Pinned Tracks needs Bitwig 6.1.4 or newer on the list above: 6.1.4, 6.1.7 or 6.1.10 on macOS (a method it needs is missing in older versions).

## Installation

1. Install Patch Bay and follow its setup steps.
2. Download the mod's ZIP from the [Releases page](../../releases). Don't unzip it. (Zoom to All Clips has no release yet; build it from source.)
3. In Patch Bay: **Mods > Add Mod…**, choose the ZIP, enable the mod (and the framework if needed).
4. Start Bitwig through Patch Bay. Remove an older version of the mod first.

## Usage in short

- **Track Height Lock:** right-click a track > *Lock / Unlock track height*. The track gets `#lock` in its comment and ` (L)` in its name and ignores all height changes. Not undoable; save to keep it.
- **Track Spacer:** right-click a track (also an effect track or the master track) > *Insert Spacer Before / After Tracks* or *Remove Spacer*. Stored as `#spacer-before` / `#spacer-after` (optionally `=30` for the size in px) in the comment. Not part of Undo; not copied when duplicating a track.
- **Zoom Toggle:** assign a key to **Zoom to Fit Selection (Toggle)** in *Settings > Shortcuts*. It zooms the selected clip to full width and half the arranger height (following the selection) and goes back on the second press.
- **Zoom to All Clips:** assign a key to **Zoom to All Clips** in *Settings > Shortcuts*. It zooms and scrolls the arranger so everything from bar 1 to the end of the last arranger clip (any track, also in closed groups) fills the width; nothing else changes.
- **Timeline Wheel Zoom:** turn the wheel over the ruler of the arranger or the detail editor (piano roll), no modifier needed. With Shift/Cmd/Alt/Ctrl held, the wheel behaves as before.
- **Pinned Tracks:** right-click a top-level track > *Pin to Top* / *Unpin*. Stored as `#pin` in the comment; undoable. Pinned tracks sit between the ruler and the scrolling tracks in every arranger column (track headers, timeline, clip launcher), followed by a thin divider in the bar line colour and a 20 px gap. They can be reordered by drag and drop within the pinned area. The pinned area scrolls on its own (with its own scroll bar when needed) and its lower edge can be dragged to resize it (empty space when taller; the height is not saved). Drag tracks into it to pin them, drag them back into the lower area to unpin them (two undo steps).
- **Mixer: Hide Tracks:** select tracks and click the eye above the mixer's section icons to hide them; click again (or with no track selected) to show them. Also in the track's right-click menu. Stored as `#mixhide` in the comment; not part of Undo.
- **Mixer: Master Track Always Visible:** the master channel sits at the right edge; the button with the fader and "M" in the bottom bar shows or hides it. Drag the grip line above the fader to change its height (not saved).
- **Export: Bypass Master Effects:** in *Export Audio*, tick **Bypass master effects** under *Options*. The master track's devices are off during the export only.
- **Output for New Tracks:** right-click in the arranger or the "add track" area > *Add Pre-Master*, or right-click a track > *Send New Tracks Here*. Stored as `#premaster` / `#newtracks` in the comment; each click is one undo step.
- **Knob Fine Wheel:** turn the wheel over a knob, volume fader or pan control: 0.5 % of the range per notch, 0.1 % with Shift. Knobs for whole numbers move one step per notch.
- **Browser Preview Volume:** select a sample, right-click the preview volume slider > **Map to Controller**, turn a knob. The **×** next to the mapping removes it. Not saved: assign again after every start of Bitwig; connect the controller before starting.

Each mod's README has the details and limits.

## Building from source

Needs JDK 25, Python 3, Bitwig Studio and BML (paths and internals in [NOTES.md](NOTES.md)).

```sh
sh tools/build-mod.sh track-spacer          # build one mod -> out/<mod-id>/
sh tools/test-java.sh track-spacer          # Java tests
sh tools/probe-layout.sh                    # track-spacer layout and painting with Bitwig's real classes
sh tools/probe-pinned.sh                    # pinned-tracks building blocks with Bitwig's real classes
sh tools/probe-master.sh                    # master-strip fader heights with Bitwig's real classes
python3 -m unittest discover -s tools       # tool tests
```

The mods use Bitwig-internal classes and are built against the Bitwig jar on your machine (the compile jar in `build/` is never committed). Zip `out/<mod-id>/` to get an installable mod.

The sources use Bitwig **6.1.7** (macOS) names. With a newer Bitwig installed (6.1.10) the scripts translate through BML's official name maps, but they still need the compile jar `build/bitwig-compile.jar` made earlier from Bitwig 6.1.7: a fresh clone can't be built with 6.1.10 alone.

## Known limits

- Prototype quality; only used in practice on Bitwig 6.1.7 (macOS).
- Track Height Lock and Track Spacer are menu-only (no shortcut) and store their tags in the track comment.
- Bitwig updates can change internal names; BML's map packs may need to catch up first.

## Disclaimer

Not affiliated with or endorsed by Bitwig GmbH. Use at your own risk and keep backups of your projects.
