package bitwigmods.zoomtoclips;

import bml.actions.ActionProvider;
import bml.actions.Actions;
import bml.api.Bml;
import bitwig.obf.AwH; // a timeline object with a start and an end (here: an arranger clip)
import bitwig.obf.BVS; // an arranger clip
import bitwig.obf.CFn; // a track's timelines
import bitwig.obf.PiT; // a track that isn't a group (also effect tracks and master tracks)
import bitwig.obf.aCZ; // the arranger panel
import bitwig.obf.aZJ; // the arranger view
import bitwig.obf.aZQ; // the holder of the arranger view
import bitwig.obf.dUD; // a scroll and zoom model (here: the arranger's time axis)
import bitwig.obf.dwF; // a widget
import bitwig.obf.dxM; // the zoom part of a scroll model (knows Bitwig's margins)
import bitwig.obf.epr; // widget tree helpers
import bitwig.obf.v3r; // a track's arranger clip timeline
import com.bitwig.base.geom.mLC; // an axis (mLC.beI = horizontal)
import com.bitwig.flt.app.Hvv; // the application
import com.bitwig.flt.document.core.master.GJy; // a group track (also the project's top level)
import com.bitwig.flt.document.core.master.TzU; // a project
import java.util.ArrayList;
import java.util.List;

/**
 * One action: the arranger's time axis shows everything from bar 1 to the end of the last arranger clip
 * (horizontal zoom and scroll position).
 *
 * Reads the end of every arranger clip on every track of the project (inside groups, also closed ones,
 * effect tracks, tracks scrolled out of view; muted clips too), takes the latest one and hands the range
 * from the project start to it to Bitwig's own "zoom to range" on the arranger's time axis (the same call
 * Bitwig's zoom to selection uses), with a little extra room on the right (ClipRange). Clip launcher clips
 * and automation are not part of the arranger clip timelines. Nothing in the project is changed; without
 * any arranger clip nothing happens.
 *
 * Which arranger: the one around the focused widget; if the focus is elsewhere (e.g. the detail editor),
 * the first shown arranger in the window. Names are Bitwig 6.1.7 (macOS). Runs on Bitwig's UI thread
 * (actions are run from the key press).
 */
public final class ZoomToClipsActions implements ActionProvider {
    private static final Bml.Mod MOD = Bml.mod("zoom-to-clips");

    /** Free room right of the last clip end, as a share of the visible width (0.06 = 6 %). The left gap is Bitwig's own margin. */
    static final double RIGHT_SHARE = 0.06;

    private static boolean loggedFailure = false;

    @Override
    public void declare(Actions actions) {
        actions.action("zoom_to_clips_all", "Zoom to All Clips")
               .category("arranger")
               .onRun(context -> zoomToClips());
    }

    private static void zoomToClips() {
        try {
            aCZ arranger = findArranger();
            if (arranger == null) {
                return;                      // no arranger shown: nothing to zoom
            }
            dUD time = timeAxis(arrangerView(arranger));
            if (time == null) {
                return;
            }
            double lastEnd = latestClipEnd(arranger);
            dxM zoom = (dxM) time.PJ3();     // the time axis' zoom model (Bitwig's own cast in dUD)
            double[] range = ClipRange.rangeFor(ClipRange.PROJECT_START, lastEnd, time.Gak(), zoom.BBg(), zoom.unz(),
                    RIGHT_SHARE);            // Gak = visible width in pixels; null without clips
            if (range != null) {
                time.beI(range[0], range[1]); // Bitwig's zoom to range: zoom now, scroll position right after
            }
        } catch (Throwable failure) {
            if (!loggedFailure) {            // log once, the key may be pressed often
                loggedFailure = true;
                MOD.log("zoom to all clips failed", failure);
            }
        }
    }

    /** End of the arranger clip that ends last, over all tracks of the arranger's project; NaN if there is none. */
    private static double latestClipEnd(aCZ arranger) {
        Object document = arranger.cdX();    // the arranger's document: the project
        if (!(document instanceof TzU project)) {
            return Double.NaN;
        }
        List<Double> ends = new ArrayList<>();
        collect(project.svk(), ends);        // svk: the project's top-level group
        return ClipRange.latestEnd(ends);
    }

    /** Clip ends of every track in this group, all levels deep, plus its effect tracks and master track. */
    private static void collect(GJy group, List<Double> ends) {
        if (group == null) {
            return;
        }
        for (Object track : group.xDy()) {   // the group's tracks and group tracks, top to bottom
            addTrack(track, ends);
        }
        for (Object track : group.iUU()) {   // the group's effect tracks
            addTrack(track, ends);
        }
        addTrack(group.smz(), ends);         // the group's master track (normally no clips)
    }

    private static void addTrack(Object track, List<Double> ends) {
        if (track instanceof GJy group) {
            collect(group, ends);
            return;
        }
        if (!(track instanceof PiT plain)) {
            return;
        }
        // The track's arranger clip timeline, as Bitwig's own document API reads it (ApiTrack.clipTimeline).
        CFn timelines = plain.ZNA();
        v3r clips = timelines == null ? null : timelines.DYQ();
        if (clips == null) {
            return;
        }
        for (Object clip : clips.beI()) {    // beI: the timeline's objects (read-only list)
            if (clip instanceof BVS && clip instanceof AwH placed) {
                ends.add(placed.oiY());      // oiY: the clip's end in beats
            }
        }
    }

    /** The arranger around the focused widget, else the first shown arranger in the window; or null. */
    private static aCZ findArranger() {
        var window = Hvv.mEL().LRq();
        if (window == null) {
            return null;
        }
        dwF focused = window.Sc3();
        if (focused != null) {
            aCZ around = (aCZ) focused.byf(aCZ.class); // byf: this widget or the nearest one around it
            if (around != null && timeAxis(arrangerView(around)) != null) {
                return around;
            }
        }
        for (Object found : epr.Gef(window, aCZ.class)) { // all arranger panels in shown parts of the window
            aCZ arranger = (aCZ) found;
            if (timeAxis(arrangerView(arranger)) != null) {
                return arranger;
            }
        }
        return null;
    }

    private static aZJ arrangerView(aCZ arranger) {
        aZQ holder = arranger.iOJ();
        return holder != null && holder.vTn() ? holder.dNa() : null; // vTn = shown
    }

    /** The arranger's horizontal scroll/zoom model (as zoom-toggle's TimeFit reaches it); or null. */
    private static dUD timeAxis(aZJ view) {
        if (view == null || !view.vTn() || view.VsA() == null || view.VsA().UIe() == null) {
            return null;
        }
        dUD time = view.VsA().UIe().MgQ(mLC.beI);
        return time != null && time.tWW() ? time : null; // tWW = it is a zoomable axis
    }
}
