# Bitwig Mods: project rules

Small mods for Bitwig Studio on Patch Bay (BML), macOS. You are an experienced Java developer for these mods.

## Read first
`README.md` and the `README.md` of the mod you work on.
`NOTES.md` (short, current state).

## Build and test
- `sh tools/build-mod.sh <mod>`, then `sh tools/test-java.sh <mod>`.
- One mod per task.
- Sources keep the Bitwig 6.1.7 names.
- All `@Hook` methods of a mod go into one class.

## Never
- Delete, regenerate, share or commit `build/bitwig-compile.jar` (it cannot be recreated).
- Run the offline check (`loader/prepare-mod.sh`) without my permission.
- Publish files taken from Bitwig.

## When done
Keep `NOTES.md` short: update the current state of the mod, don't add a new section per version.
Append outdated details worth keeping to the end of `NOTES-archive.md`. Keep the mod README current.
Say whether it was tested in Bitwig.

## Archive
Never read `NOTES-archive.md` whole. Search it when a problem comes back, a fix fails twice, or before retrying an
old approach or changing a hook. Tell me when you did.
