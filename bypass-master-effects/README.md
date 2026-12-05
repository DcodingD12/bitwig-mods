# Export: Bypass Master Effects

A new option in **Export Audio** under *Options*: **Bypass master effects**. When it is ticked, the devices on
the **master** track are switched off for the export and switched on again afterwards. Devices that were already
off stay off.

No other mod or framework is needed.

**Prototype (0.1.0-dev.2), used on Bitwig 6.1.7 (macOS):** the option appears, and an export switched the master
devices off and on again. Cancelled and failed exports have not been tested. Not tested on Windows or Linux.
Save your project before exporting and check afterwards that the master devices are on again.

## What stays active

The master fader, and the devices on tracks, groups and effect tracks. Without a limiter on the master the
export can clip, especially in 16 or 24 bit.

## Limits

- The option is off every time the export window opens.
- Switching off and on again are two Undo steps, both named "Bypass Master Effects".
- If a device's on/off switch is automated, the automation may switch it on during the export.
- Only the devices directly in the master's device chain are switched (a container switches off as a whole).
- With "Stem Export: Bus FX" and its stem option, the master devices are switched off for every stem, so the
  stems are without master effects (untested).
- If Bitwig crashes during an export, don't save a recovered project without checking the master devices.

## Bitwig versions

Written against Bitwig 6.1.4 names (macOS), like the other mods in this repository, so BML's map packs
translate it to other versions. Checked offline (names only):

| Bitwig | macOS | Windows | Linux |
|---|---|---|---|
| 6.0, 6.0.11 | name check passed | name check passed | name check passed |
| 6.1, 6.1.1 | name check passed | name check passed | name check passed |
| 6.1.2, 6.1.3 | name check passed | name check passed | name check passed |
| 6.1.4 | reference build | name check passed | name check passed |
| 6.1.7 | tested in Bitwig | name check passed | name check passed |
| 6.1.10 | name check passed | not checked | not checked |

The name check only shows that every Bitwig name the mod uses exists in that version.
Checked for 0.1.0-dev.2 with the map packs of BML 0.36.0-dev.17.
**Not tested in Bitwig on Windows or Linux.**
