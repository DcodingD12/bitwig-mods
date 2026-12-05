# Arranger: Output for New Tracks

New audio and instrument tracks automatically get a track of your choice as their output, for example a mix bus.

**Prototype (0.2.0-dev.1), reported working on Bitwig 6.1.7 (macOS).** Not tested on Windows or Linux.
It changes the routing of your project: try it in a copy first, with the volume turned down.

Needs the mod **Framework: Actions and Menus**, enabled.

## Add Pre-Master

Right-click in the arranger, the empty "add track" area or a track (**Add Track**) > **Add Pre-Master**.

1. An effect track **Pre-Master** is created. Bitwig shows effect tracks next to the master: above it in the
   arranger, left of it in the mixer. Its output is the master.
2. New audio and instrument tracks are sent to it.
3. Tracks, groups and effect tracks that went straight to the master are sent to it too.
4. Later "Add Effect Track" puts the new track in front of the Pre-Master and sends it there. A new empty group
   from "Add Group Track" is sent there too.

All of this is one Undo step. The row is hidden while the project has a Pre-Master.

## Another target

1. Right-click the track that new tracks should go to (an audio track, group or effect track) >
   **Send New Tracks Here**.
2. Create a new audio or instrument track: its output is that track.
3. To stop: right-click the same track > **Stop Sending New Tracks Here**.

There is one target per project. Choosing another track moves it there. Both menu clicks are Undo steps.

## What stays as it is

- Duplicated, pasted and moved tracks keep their output.
- Tracks created **inside a group** keep Bitwig's output.
- Without a Pre-Master, new effect and group tracks are not redirected.
- Opening a project changes nothing.

## How it is stored

`#newtracks` in the comment of the target track, `#premaster` in the comment of the Pre-Master. The routing itself is Bitwig's own and stays without the mod.

## Limits

- Every way of making a new track at the top level should count, including dropping a sample or device on the
  empty area (not every way has been checked).
- If you duplicate the target track, the copy gets the tag too; the first tagged track in the list counts.
- A track sent to the target probably keeps that output when you group it, so it would not run through the
  group (not checked). Set its output by hand then.
- Effect tracks made another way (duplicate, dropping a device on the effect area) keep Bitwig's output and may
  end up behind the Pre-Master.
- Keep the sends to the Pre-Master at zero, otherwise you hear those tracks twice.
- Hidden effect tracks also hide the Pre-Master.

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
Checked for 0.2.0-dev.1 with the map packs of BML 0.36.0-dev.17.
**Not tested in Bitwig on Windows or Linux.**

It is a pre-release; expect rough edges.
