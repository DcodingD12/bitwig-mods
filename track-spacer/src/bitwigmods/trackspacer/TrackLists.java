package bitwigmods.trackspacer;

import com.bitwig.flt.document.core.master.GJy; // a group track (also the project's top level)
import com.bitwig.flt.document.core.master.sJU; // a track (channel); effect tracks and master tracks too

import java.util.ArrayList;
import java.util.List;

/**
 * Which arranger list a track sits in. A group (or the project's top level) shows two lists:
 *  - its tracks and group tracks (main list, group.xDy()), as in every version of this mod;
 *  - below them its effect tracks (group.iUU()) and, at the top level only, the project's master track
 *    (group.smz()). In Bitwig's arranger these rows sit in the same scrolling list as the tracks
 *    (bCf.Gef: effect section, then the master row), built through the same row classes.
 * A group's own master track has no arranger row of its own (the group header row stands for it): no list.
 *
 * Names are Bitwig 6.1.7 (macOS).
 */
final class TrackLists {
    private TrackLists() {
    }

    /** The list a track sits in: its group, whether it is the effect/master list, the tracks top to bottom. */
    record Place(GJy group, boolean mix, List<sJU> order) {
    }

    /** Where the track sits, or null if it has no arranger row of its own (or isn't in a project). */
    static Place placeOf(sJU track) {
        GJy root = track.TUb(); // TUb: the project's top-level group
        if (root != null && root.smz() == track) { // smz: the project's master track
            return new Place(root, true, mixList(root, root));
        }
        GJy group = track.QJW(); // the group (or the top level) holding the track
        if (group == null) {
            return null;
        }
        List<sJU> main = tracks(group.xDy()); // xDy: the group's tracks, top to bottom
        if (main.contains(track)) {
            return new Place(group, false, main);
        }
        if (group.smz() == track) {
            return null; // a group's own master track
        }
        List<sJU> mix = mixList(group, root);
        return mix.contains(track) ? new Place(group, true, mix) : null;
    }

    /** Effect tracks top to bottom, then (top level only) the project's master track. */
    static List<sJU> mixList(GJy group, GJy root) {
        return SpacerPlan.mixLane(tracks(group.iUU()), (sJU) group.smz(), group == root); // iUU: the effect tracks
    }

    static List<sJU> tracks(List<?> items) {
        List<sJU> out = new ArrayList<>();
        for (Object item : items) {
            if (item instanceof sJU t) {
                out.add(t);
            }
        }
        return out;
    }
}
