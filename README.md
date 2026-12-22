# Bitwig Mods

Small workflow mods for [Bitwig Studio](https://www.bitwig.com/) on [Patch Bay](https://github.com/shaboogen-dev/Patchbay) (BML). By Silent Orbit.

| Mod | What it does |
|---|---|
| [**Track Height Lock**](track-height-lock/README.md) | Lock the arranger height of chosen tracks. |
| [**Track Spacer**](track-spacer/README.md) | Gaps above or below tracks, without extra tracks. |
| [**Zoom Toggle**](zoom-toggle/README.md) | One key zooms the selected clip, press again to go back. |
| [**Timeline Wheel Zoom**](timeline-wheel-zoom/README.md) | Mouse wheel over the ruler zooms the timeline. |
| [**Pinned Tracks**](pinned-tracks/README.md) | Keep tracks fixed at the top of the arranger. |
| [**Mixer: Hide Tracks**](mixer-hide/README.md) | Hide tracks in the mixer with an eye button. |
| [**Mixer: Master Track Always Visible**](master-strip/README.md) | The master channel stays at the right edge. |
| [**Export: Bypass Master Effects**](bypass-master-effects/README.md) | Export without the master track's devices. |
| [**Output for New Tracks**](new-track-output/README.md) | Route new tracks to a Pre-Master or any track. |
| [**Mixer: Meter Colors**](meter-colors/README.md) | Own colours and dB borders for the level meters. |
| [**Knob Fine Wheel**](knob-fine-wheel/README.md) | Fine steps with the mouse wheel on knobs, faders and pan. |
| [**Browser Preview Volume**](browser-preview-volume/README.md) | Map the preview volume to a MIDI controller. |

All are **pre-releases** for macOS. Meter Colors, Output for New Tracks and Browser Preview Volume are tested on **Bitwig 6.1.10**.
The other mods were used on **6.1.7**; on 6.1.10 only their name check passed (not tested yet).
Windows and Linux are untested. Details are in each mod's README.

## Install
1. Install Patch Bay.
2. Download the mod's ZIP from [Releases](../../releases). Don't unzip it.
3. In Patch Bay: **Mods > Add Mod…**, enable the mod. Remove an older version first.
4. Start Bitwig through Patch Bay.

Some mods also need **Framework: Actions and Menus** or **Framework: Settings** (see their README).

## Build from source
Needs JDK 25, Python 3, Bitwig and BML (details in [NOTES.md](NOTES.md)).

```sh
sh tools/build-mod.sh track-spacer    # build -> out/<mod-id>/
sh tools/test-java.sh track-spacer    # tests
python3 -m unittest discover -s tools # tool tests
```

The sources use Bitwig 6.1.7 names. With a newer Bitwig you still need `build/bitwig-compile.jar` made from 6.1.7.

## Disclaimer
Not affiliated with Bitwig GmbH. Use at your own risk and keep backups of your projects.
