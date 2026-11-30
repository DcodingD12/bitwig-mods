package bitwigmods.newtrackoutput;

import bitwig.obf.PiT; // a track (its audio channel)
import com.bitwig.flt.document.core.master.GJy; // a group track (also the project's top level)
import com.bitwig.flt.document.core.master.sJU; // a track or group track

import java.util.ArrayList;
import java.util.List;

/**
 * Finds tracks in a project. Used by the menu and by the hooks (no framework class here, so the hooks work
 * without the framework).
 *
 * Names are Bitwig 6.1.7 (macOS).
 */
final class Targets {
    private Targets() {
    }

    /** Every track of the project below the top level: tracks, groups and what is in them, effect tracks. */
    static List<sJU> all(GJy top) {
        List<sJU> tracks = new ArrayList<>();
        collect(top, tracks);
        for (Object effect : top.iUU()) { // effect tracks
            if (effect instanceof sJU track) {
                tracks.add(track);
            }
        }
        return tracks;
    }

    private static void collect(GJy group, List<sJU> into) {
        for (Object child : group.xDy()) { // the group's tracks
            if (child instanceof sJU track) {
                into.add(track);
                if (track instanceof GJy inner) {
                    collect(inner, into);
                }
            }
        }
    }

    /** The first track tagged as the target, or null. */
    static sJU tagged(GJy top) {
        for (sJU track : all(top)) {
            if (OutputRule.isTarget(track.wze())) { // wze: comment
                return track;
            }
        }
        return null;
    }

    /** Where the Pre-Master sits among the effect tracks, or -1. */
    static int premasterIndex(GJy top) {
        List<?> effects = top.iUU(); // effect tracks
        for (int i = 0; i < effects.size(); i++) {
            if (effects.get(i) instanceof PiT track && OutputRule.isPremaster(track.wze())) {
                return i;
            }
        }
        return -1;
    }

    /** The Pre-Master, or null. */
    static PiT premaster(GJy top) {
        int index = premasterIndex(top);
        return index < 0 ? null : (PiT) top.iUU().get(index);
    }

    /** Tags this track as the target for new tracks and removes the tag everywhere else; null: no target. */
    static void setTarget(GJy top, sJU chosen) {
        for (sJU track : all(top)) {
            String comment = track.wze() == null ? "" : track.wze();
            String changed = track == chosen ? OutputRule.withTag(comment)
                    : OutputRule.isTarget(comment) ? OutputRule.withoutTag(comment) : comment;
            if (!changed.equals(comment)) {
                track.Heb(changed); // Bitwig's comment setter
            }
        }
    }

    /** Sends one channel to another; false if Bitwig did not take it. */
    static boolean send(PiT from, PiT to) {
        from.kWU().BBg(to.xx()); // kWU: output chooser, xx: the channel as an output
        return from.kWU().mEL() == to.xx(); // mEL: current output
    }

    /** The audio channel other tracks can be sent to: the track itself, or a group's master; else null. */
    static PiT channel(sJU track) {
        if (track instanceof PiT channel) {
            return channel;
        }
        if (track instanceof GJy group && group.smz() instanceof PiT master) { // smz: the group's master
            return master;
        }
        return null;
    }
}
