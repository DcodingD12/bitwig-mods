# Devices: Knob Fine Wheel

Turn the mouse wheel over a knob, volume fader or pan control to change its value in small steps.

## Where it works

- knobs on the panels of Bitwig's own devices,
- knobs in a device's **parameter list** (the list on the left of a plug-in device, for example for VST3 plug-ins),
- track volume faders in the mixer and in the arranger's track headers, including the flat volume slider,
- track pan controls (slider or knob) in the mixer and the track headers.

## How to use

Move the mouse over the control and turn the wheel. No click needed.

| Input | Change per wheel notch |
|---|---|
| Wheel | 0.5 % of the range |
| Shift + wheel | 0.1 % of the range |

- Wheel up raises the value; on pan it moves to the right.
- Only the control itself reacts. Next to it the wheel scrolls as usual.
- Knobs for whole numbers move one step per notch (Shift makes no difference there).
- With Cmd, Ctrl or Alt held, the wheel behaves as before.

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
**Not tested in Bitwig on Windows or Linux.**

Tried in Bitwig only on 6.1.7 (macOS), by user tests: device knobs, parameter list and volume faders.
Pan was added in 0.4.0.

Needs [Patch Bay](https://github.com/shaboogen-dev/Patchbay) with BML. No framework needed.

## Known limits (prototype)

- Stepped plug-in parameters (for example ON / OFF in the parameter list) may need many notches to flip.
- Other sliders, number fields and buttons are unchanged.
- Step sizes and direction are fixed (constants in `WheelStep.java`). With macOS "natural scrolling" the direction may feel reversed.
- How the changes are grouped in Undo and recorded as automation has not been checked.
