package bitwigmods.zoomtoggle;

import bitwig.obf.BVS; // an arranger clip (note or audio)
import bitwig.obf.aGq; // the arranger's track list widget (owns the selection model)
import bitwig.obf.aZJ; // the arranger view
import bitwig.obf.bDm; // one track row (clip lane plus open automation lanes)
import bitwig.obf.buH; // the clip lane of one kind of track row
import bitwig.obf.bvc; // the clip lane of the other kind of track row
import bitwig.obf.drf; // Bitwig's UI (here: lay out now)
import bitwig.obf.buZ; // the widget with all track rows (Bitwig's "zoom lane heights" step lives here)
import bitwig.obf.cxg; // an observable list (here: the selected clips)
import bitwig.obf.oxD; // what a clip sits in (knows its track)
import bitwig.obf.doe; // a callback that runs once per frame, before layout and painting
import bitwig.obf.dre; // one frame's time
import bitwig.obf.dsB; // Bitwig's frame clock
import bitwig.obf.dwF; // a widget
import bitwig.obf.epr; // widget tree helpers
import bitwig.obf.loD; // a listener for an observable list
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import com.bitwig.flt.document.core.iface.zCn; // a track

/**
 * While zoomed: when the selected CLIPS change, the zoom follows: the tracks of the selected clips are fitted,
 * the previous ones go back. Selecting only a track, or clicking into empty space (no clip selected), changes nothing.
 *
 * How (Bitwig 6.1.7, read from the bytecode):
 * - The arranger's selected objects (clips) are an observable list: aZJ.eNb() (arranger timeline) .yX3()
 *   (object selection, the one Bitwig's bjs/bkb use) .jvQ(). A clip (BVS) -> ZRB() (its lane) -> GwM() (its track),
 *   the same way Bitwig's bkb.scr() gets the lanes of the selected clips.
 * - Heights: only the clip lane (bvc or buH) of the track's row is stepped, 20 px per step.
 * - The listener only notes "changed"; the work runs once on the next frame (Bitwig's frame clock),
 *   so a selection change is finished first and several events become one step.
 *
 * Any error: following stops (FollowState.fail). Everything runs on Bitwig's UI thread.
 */
final class SelectionFollower implements loD, doe {
    private static final SelectionFollower INSTANCE = new SelectionFollower();
    private static final FollowState<Object> STATE = new FollowState<>();

    private static aZJ view;       // the arranger view we zoomed in
    private static cxg selection;  // the observable list of selected clips we listen to
    private static dsB clock;      // registered only while one step is waiting for the next frame
    private static boolean loggedFailure = false;
    private static final HeightFit<Object> FIT = new HeightFit<>();
    // Set between a successful first fit() and release(). Not FIT.active(): a row that already fits needs no
    // step, and going back must still not run the fixed 40 steps on it.
    private static boolean fitMode = false;
    private static List<Object> fittedClips = List.of(); // the clips the view was last fitted to

    private SelectionFollower() {
    }

    /**
     * The tracks of the selected arranger clips (each once; empty = no clip selected),
     * or null if unknown (no arranger view, any error). Bitwig's lane mode does not matter here.
     */
    static List<Object> selectedClipTracks(aZJ arrangerView) {
        try {
            cxg clips = clipSelection(arrangerView);
            return clips == null ? null : clipTracks(clips);
        } catch (Throwable failure) {
            failed("could not read the selected clips", failure);
            return null;
        }
    }

    /**
     * Zoomed in on these tracks. Starts listening to the clip selection.
     * Errors only switch following off.
     */
    static void start(aZJ arrangerView, List<Object> tallTracks) {
        try {
            stopListening();
            cxg clips = clipSelection(arrangerView);
            if (clips == null || tallTracks == null) {
                return;
            }
            STATE.start(tallTracks);
            fittedClips = items(clips);
            view = arrangerView;
            selection = clips;
            selection.beI(INSTANCE);       // cxg.beI(loD) = add listener
        } catch (Throwable failure) {
            STATE.fail();
            stopListening();
            failed("could not start following the selection", failure);
        }
    }

    /** Zooming out: stops listening. */
    static void stop() {
        stopListening();
        STATE.end(List.of());
    }

    /** Makes these tracks' clip lanes fill their share of the visible arranger; false if heights can't be read (nothing changed then). */
    static boolean fit(aZJ arrangerView, List<Object> tracks) {
        HeightFit.Rows<Object> rows = rowAccess(arrangerView);
        if (rows == null) {
            return false;
        }
        if (!fitMode) {
            FIT.clear(); // nothing of an earlier, broken zoom is undone later
        }
        String before = describe(rows, tracks);
        boolean fitted = FIT.fit(tracks, rows);
        ZoomToggleActions.log("fit " + fitted + ": target " + rows.viewport() / Math.max(1, tracks.size())
                + ", clip lane heights " + before + " -> " + describe(rows, tracks), null);
        fitMode |= fitted;
        return fitted;
    }

    private static String describe(HeightFit.Rows<Object> rows, List<Object> tracks) {
        StringBuilder text = new StringBuilder();
        for (Object track : tracks) {
            text.append(text.length() == 0 ? "" : "/").append(rows.height(track));
        }
        return text.toString();
    }

    /** Takes the fitted tracks back to their old height; false if the track rows weren't found. */
    static boolean release(aZJ arrangerView) {
        HeightFit.Rows<Object> rows = rowAccess(arrangerView);
        fitMode = false;
        if (rows == null) {
            FIT.clear();
            return false;
        }
        FIT.releaseAll(rows);
        return true;
    }

    private static HeightFit.Rows<Object> rowAccess(aZJ arrangerView) {
        buZ list = trackRows(arrangerView);
        if (list == null) {
            return null;
        }
        dwF scrolling = arrangerView.ocs().rcd(); // the visible part of the track list
        dwF visible = scrolling != null ? scrolling : arrangerView.ocs();
        // Only the CLIP lane is measured and stepped. Bitwig's own step (buZ.beI) also steps every open
        // automation lane of the track, so with automation open the heights would be wrong in both directions.
        return new HeightFit.Rows<Object>() {
            @Override
            public long viewport() {
                // cBV = widget height; the zoomed clips fill only this share of it
                return visible.vTn() ? (long) (visible.cBV() * ZoomToggleActions.HEIGHT_SHARE) : 0;
            }

            @Override
            public long height(Object track) {
                dwF lane = clipLane(list, track);
                return lane == null ? 0 : lane.cBV();
            }

            @Override
            public void step(Object track, int direction) {
                dwF lane = clipLane(list, track);
                if (lane instanceof bvc clips) {
                    clips.beI(direction);   // one 20 px step of this lane only
                } else if (lane instanceof buH clips) {
                    clips.beI(direction);
                } else {
                    return;
                }
                drf.EO().cIi();             // lay out now, so the next height is right
            }

            @Override
            public void show(Object track) {
                dwF lane = clipLane(list, track);
                if (lane != null) {         // scroll it into view, as Bitwig's step does with the row
                    lane.beI(0L, 0L, lane.rtK(), lane.cBV(), 0f, -1.0f, false);
                }
            }
        };
    }

    /** The clip lane of this track's shown row (not of a track nested in it), or null. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static dwF clipLane(buZ list, Object track) {
        bDm[] row = new bDm[1];
        Consumer firstRow = widget -> {
            bDm candidate = (bDm) widget;
            if (row[0] == null && candidate.lIt() == track && candidate.vTn()) {
                row[0] = candidate;
            }
        };
        epr.beI(list, bDm.class, firstRow);
        if (row[0] == null) {
            return null;
        }
        dwF[] lane = new dwF[1];
        Consumer ownLane = widget -> {
            dwF candidate = (dwF) widget;
            if (lane[0] == null && candidate.vTn() && candidate.byf(bDm.class) == row[0]) {
                lane[0] = candidate;
            }
        };
        epr.beI(row[0], bvc.class, ownLane);
        epr.beI(row[0], buH.class, ownLane);
        return lane[0];
    }

    // ---- selection listener (loD): only notes the change, the work waits for the next frame ----

    @Override
    public void insertedItems(cxg list, int from, int count) {
        selectionChanged();
    }

    @Override
    public void aboutToRemoveItems(cxg list, int from, int count) {
        selectionChanged(); // the removal itself happens after this call; the step runs later anyway
    }

    @Override
    public void changedItems(cxg list, int from, int count) {
        selectionChanged();
    }

    @Override
    public void aboutToChangeItems(cxg list, int from, int count) {
    }

    @Override
    public void addedAsListenerTo(cxg list) {
    }

    @Override
    public void aboutToRemoveAsListenerFrom(cxg list) {
    }

    private static void selectionChanged() {
        try {
            if (STATE.requestFollow() && clock == null) {
                clock = dsB.Gef(INSTANCE); // run aboutToPaint once, on the next frame
            }
        } catch (Throwable failure) {
            STATE.fail();
            failed("could not schedule following the selection", failure);
        }
    }

    // ---- the step itself, once on the next frame (doe) ----

    @Override
    public void aboutToPaint(dre frame) {
        unregisterClock(); // one shot
        try {
            boolean usable = view != null && view.vTn(); // vTn = shown
            List<Object> wanted = usable && selection != null ? clipTracks(selection) : List.of();
            FollowState.Step<Object> step = STATE.follow(wanted);
            // also with unchanged tracks: a clip click after resizing the window fits again
            if (fitMode && !wanted.isEmpty()) {
                STATE.begin();
                if (!fit(view, STATE.tall())) {
                    failed("clip lane not found, height not adjusted", null);
                }
                List<Object> clips = items(selection);
                if (TimeFit.active() && !clips.equals(fittedClips)) {
                    fittedClips = clips;
                    TimeFit.fit(view); // other clips selected: their width must follow as well
                }
                STATE.finish();
            }
        } catch (Throwable failure) {
            STATE.fail();
            failed("following the selection failed", failure);
        }
    }

    // ---- helpers ----

    /** The arranger's observable list of selected objects (clips), or null. */
    private static cxg clipSelection(aZJ arrangerView) {
        if (arrangerView == null || arrangerView.eNb() == null || arrangerView.eNb().yX3() == null) {
            return null;
        }
        return arrangerView.eNb().yX3().jvQ(); // BPz (arranger timeline) -> WSI (object selection) -> list
    }

    /** The tracks of the selected clips (each once); other selected objects are skipped. */
    private static List<Object> clipTracks(cxg clips) {
        return FollowState.tracksOf(items(clips), SelectionFollower::trackOfClip);
    }

    private static List<Object> items(cxg list) {
        List<Object> items = new ArrayList<>();
        for (int i = 0; i < list.Gef(); i++) { // cxg.Gef() = size, Gef(int) = item
            items.add(list.Gef(i));
        }
        return items;
    }

    private static Object trackOfClip(Object item) {
        if (!(item instanceof BVS clip)) {
            return null;
        }
        oxD lane = clip.ZRB();
        zCn track = lane == null ? null : lane.GwM();
        return track;
    }

    /**
     * The outermost buZ under the arranger's track list = the one Bitwig's action uses (aGq field gNZ).
     * epr.beI visits parents before children, so the first buZ found is not one nested in a group.
     * Searched inside the scrolling part only (aGj.rcd(), the scroll view around Bitwig's list): the mod
     * "Pinned Tracks" adds a second list above it, which would be found first otherwise.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    static buZ trackRows(aZJ arrangerView) {
        aGq trackList = arrangerView == null ? null : arrangerView.ocs();
        if (trackList == null) {
            return null;
        }
        buZ[] found = new buZ[1];
        Consumer first = widget -> {
            if (found[0] == null) {
                found[0] = (buZ) widget;
            }
        };
        dwF scrolling = trackList.rcd(); // the scroll view around Bitwig's own track list
        epr.beI(scrolling != null ? scrolling : trackList, buZ.class, first);
        // sanity check: it must belong to this arranger view (buZ.XzC() = its arranger view)
        return found[0] != null && found[0].XzC() == arrangerView ? found[0] : null;
    }

    private static void stopListening() {
        unregisterClock();
        if (selection != null) {
            try {
                selection.Gef(INSTANCE); // cxg.Gef(loD) = remove listener
            } catch (Throwable ignored) {
                // the list may be gone with its project; nothing left to undo
            }
        }
        selection = null;
        view = null;
    }

    private static void unregisterClock() {
        if (clock != null) {
            try {
                clock.beI(); // unregister from the frame clock
            } catch (Throwable ignored) {
                // already gone
            }
            clock = null;
        }
    }

    private static void failed(String what, Throwable failure) {
        if (!loggedFailure) {
            loggedFailure = true;
            ZoomToggleActions.log(what, failure);
        }
    }
}
