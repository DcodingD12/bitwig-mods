# Browser: Preview Volume

Set the volume of the browser's sample preview (the small slider left of the waveform) with a knob or
fader on your MIDI controller.

**Prototype.** Tried in Bitwig 6.1.7 (macOS) by user tests: assigning a knob and moving the slider with it.

## Setup

1. Connect the controller **before** you start Bitwig. The mod reads it directly from the operating system
   (Java MIDI); no setup in Bitwig is needed for this.
2. Select a sample in the browser, right-click the preview volume slider and choose **Map to Controller**.
3. While Bitwig's turning ring shows on the slider, move the knob or fader. It is assigned at once, the ring
   disappears and the slider follows. (**Stop Mapping** in the same menu ends the waiting.)

The same menu then shows the assignment like Bitwig's own mappings, for example **CC77 (Ch. 1)** under
*Mappings from Arturia KeyStep 37*. Its **×** removes it.
Choosing **Map to Controller** again replaces it.

## How it behaves

- Absolute controls only: CC value 0 is the bottom of the slider, 127 the top.
- The slider jumps to the control's position (no pickup / takeover).
- The control change is not swallowed: if the same CC is mapped to something else, or goes to an
  instrument track, that happens too. Use a free control.
- One control, identified by device, CC number and MIDI channel.
- The assignment is not saved: after every start of Bitwig the slider is unassigned. Until you quit Bitwig it
  applies to all projects.
- The preview player must have been shown once since the project was opened.

## Known limits

- Endless encoders that send relative values don't work.
- A controller connected or replugged while Bitwig runs is only seen after a restart of Bitwig.

## Bitwig versions

Written against Bitwig 6.1.4 names (macOS), like the other mods in this repository, so BML's map packs
translate it to other versions. Checked offline (names only):

| Bitwig | macOS | Windows | Linux |
|---|---|---|---|
| 6.0, 6.0.11, 6.1, 6.1.1, 6.1.2, 6.1.3 | name check passed | name check passed | name check passed |
| 6.1.4 | reference build | name check passed | name check passed |
| 6.1.7 | tested in Bitwig | name check passed | name check passed |
| 6.1.10 | name check passed | not checked | not checked |

The name check only shows that every Bitwig name the mod uses exists in that version.
**Not tested in Bitwig on Windows or Linux.** There the MIDI part may not work: on those systems a MIDI input
can often be opened by only one program, so the mod may not get a controller that Bitwig is already using.

Needs [Patch Bay](https://github.com/shaboogen-dev/Patchbay) with BML. No framework needed.
