package bitwigmods.zoomtoggle;

import bitwig.obf.aZJ; // the arranger view
import bitwig.obf.dUD; // a scroll and zoom model (here: the arranger's time axis)
import bitwig.obf.doe; // a callback that runs once per frame, before layout and painting
import bitwig.obf.dre; // one frame's time
import bitwig.obf.dsB; // Bitwig's frame clock
import com.bitwig.base.geom.mLC; // an axis (mLC.beI = horizontal)

/**
 * The width: the selected clips fill the visible time axis, and going back restores the old view.
 *
 * Uses Bitwig's own "zoom to selection" on the arranger's time axis (dUD.Hqm), not the toggle action
 * "zoom to fit selection or previous" (which may jump back instead of fitting). It runs a few frames after the
 * key press: hiding or showing the clip launcher changes the arranger's width, and the zoom must be computed
 * from the new width. The view from before the first fit (zoom and scroll position) is kept for the way back.
 * Names are Bitwig 6.1.7 (macOS). Everything runs on Bitwig's UI thread.
 */
final class TimeFit implements doe {
    /** Frames to wait until the new layout (launcher hidden or shown) is in place. */
    private static final int FRAMES = 3;
    private static final TimeFit INSTANCE = new TimeFit();

    private static aZJ view;
    private static dsB clock;
    private static int framesLeft;
    private static boolean restoring;

    private static boolean saved = false;
    private static double savedZoom;
    private static long savedOffset;

    private TimeFit() {
    }

    /** Fits the selected clips into the width. False if the time axis wasn't found (nothing done then). */
    static boolean fit(aZJ arrangerView) {
        dUD time = timeAxis(arrangerView);
        if (time == null) {
            return false;
        }
        if (!saved) {
            savedZoom = time.af();       // zoom
            savedOffset = time.VNw();    // scroll position
            saved = true;
        }
        schedule(arrangerView, false);
        return true;
    }

    /** True while the old view is kept: going back then uses restore(). */
    static boolean active() {
        return saved;
    }

    /** Goes back to the view from before the first fit. */
    static void restore(aZJ arrangerView) {
        if (saved) {
            schedule(arrangerView, true);
        }
    }

    private static void schedule(aZJ arrangerView, boolean back) {
        view = arrangerView;
        restoring = back;
        framesLeft = FRAMES;
        if (clock == null) {
            clock = dsB.Gef(INSTANCE); // calls aboutToPaint every frame until unregistered
        }
    }

    @Override
    public void aboutToPaint(dre frame) {
        if (--framesLeft > 0) {
            return;
        }
        unregister();
        try {
            dUD time = timeAxis(view);
            if (time == null) {
                saved &= !restoring;
                return;
            }
            if (restoring) {
                saved = false;
                time.beI(savedZoom, true, false);
                time.Gef(savedOffset);
            } else {
                time.Hqm();              // Bitwig's "zoom to selection" on this axis: full width
            }
        } catch (Throwable failure) {
            saved = false;
            ZoomToggleActions.log("setting the time zoom failed", failure);
        } finally {
            view = null;
        }
    }

    private static void unregister() {
        if (clock != null) {
            try {
                clock.beI();
            } catch (Throwable ignored) {
                // already gone
            }
            clock = null;
        }
    }

    /** The arranger's horizontal scroll/zoom model, the way Bitwig's arranger zoom actions reach it; or null. */
    private static dUD timeAxis(aZJ arrangerView) {
        if (arrangerView == null || !arrangerView.vTn() || arrangerView.VsA() == null
                || arrangerView.VsA().UIe() == null) {
            return null;
        }
        dUD time = arrangerView.VsA().UIe().MgQ(mLC.beI);
        return time != null && time.tWW() ? time : null; // tWW = it is a zoomable axis
    }
}
