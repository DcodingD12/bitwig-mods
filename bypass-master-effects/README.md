# Export: Bypass Master Effects

Adds the option **Bypass master effects** to *Export Audio* > *Options*. The devices on the master track are
off during the export and on again afterwards.

**Save before exporting and check afterwards that the master devices are on again.**

## Limits
- Off every time the export window opens.
- Only the master's devices; without a limiter there the export can clip.
- Creates two Undo steps. Device on/off automation may switch a device back on.
- Cancelled and failed exports and stem export with bus effects are untested.

## Bitwig versions

Tested on 6.1.7 (macOS). Name check only (not tested in Bitwig): macOS 6.0 – 6.1.10, Windows and Linux 6.0 – 6.1.7.
