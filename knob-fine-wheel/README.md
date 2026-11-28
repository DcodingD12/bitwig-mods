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

- Works in Bitwig 6.1.7 on macOS (user tests: device knobs, parameter list, volume faders). Pan was added in 0.4.0.
- BML's name check passes on macOS 6.0 – 6.1.7; only 6.1.7 has been tried in Bitwig.
- Windows and Linux: not checked, not tested.

Needs [Patch Bay](https://github.com/shaboogen-dev/Patchbay) with BML. No framework needed.

## Known limits (prototype)

- Stepped plug-in parameters (for example ON / OFF in the parameter list) may need many notches to flip.
- Other sliders, number fields and buttons are unchanged.
- Step sizes and direction are fixed (constants in `WheelStep.java`). With macOS "natural scrolling" the direction may feel reversed.
- How the changes are grouped in Undo and recorded as automation has not been checked.
