package bitwigmods.newtrackoutput;

import bitwig.obf.Eoh; // optional second argument of "Create Effect Track" (unused)
import bitwig.obf.PiT; // a track (its audio channel)
import com.bitwig.flt.document.core.master.CmH; // a project
import com.bitwig.flt.document.core.master.GJy; // a group track (also the project's top level)
import com.bitwig.flt.document.core.master.sJU; // a track or group track

import java.util.ArrayList;
import java.util.List;

/**
 * "Add Pre-Master": an effect track "Pre-Master" in front of the master. It becomes the target for new tracks,
 * and every track, group and effect track that went straight to the master now goes to it. Its own output stays
 * the master. One Undo step.
 *
 * An effect track, because Bitwig shows those next to the master by itself (above it in the arranger, left of
 * it in the mixer), and new instrument and audio tracks never end up behind it.
 *
 * Names are Bitwig 6.1.7 (macOS).
 */
final class PreMaster {
    private static final String NAME = "Pre-Master";

    private PreMaster() {
    }

    /** Creates the Pre-Master. Returns a short text for the log. */
    static String add(GJy top) {
        PiT master = top.smz(); // the project's master track
        if (master == null) {
            return "no master track found";
        }
        if (Targets.premaster(top) != null) {
            return "there is a Pre-Master already";
        }
        CmH project = master.cc_();
        project.beI("Add " + NAME, false); // opens one undo step
        try {
            PiT premaster = create(top);
            Targets.setTarget(top, premaster);
            int moved = 0;
            int refused = 0;
            for (sJU track : Targets.all(top)) {
                PiT channel = Targets.channel(track);
                if (channel == null || channel == premaster || channel.kWU().mEL() != master.xx()) {
                    continue; // only what goes straight to the master
                }
                if (Targets.send(channel, premaster)) {
                    moved++;
                } else {
                    refused++;
                }
            }
            return "Pre-Master added, " + moved + " tracks sent to it, " + refused + " refused";
        } finally {
            project.beI(false); // always closes the undo step
        }
    }

    private static PiT create(GJy top) {
        List<Object> before = new ArrayList<>(top.iUU());
        top.beI(-1, (Eoh) null); // Bitwig's "Create Effect Track", at the end
        for (Object child : top.iUU()) {
            if (child instanceof PiT track && !before.contains(track)) {
                track.d_(NAME);                          // title
                track.Heb(OutputRule.PREMASTER_TAG);     // comment
                return track;
            }
        }
        throw new IllegalStateException("Bitwig did not create an effect track");
    }
}
