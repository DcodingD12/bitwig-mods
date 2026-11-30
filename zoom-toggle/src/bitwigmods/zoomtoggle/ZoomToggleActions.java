package bitwigmods.zoomtoggle;

import bml.actions.ActionProvider;
import bml.actions.Actions;
import bml.api.Bml;
import bitwig.obf.aCZ; // the arranger panel (also holds Bitwig's arranger actions)
import bitwig.obf.aZJ; // the arranger view (knows whether the clip launcher is shown)
import bitwig.obf.aZQ; // the holder of the arranger view
import com.bitwig.flt.app.Hvv; // the application
import java.util.List;

/**
 * One action: zoom the selected arranger clip(s) to the full width and half the height of the arranger; again: back.
 *
 * Only clips are zoomed. With no clip selected, or after a click in an automation lane (LastPress), the key does
 * nothing. The clip launcher is hidden while zoomed,
 * because it shares its rows with the arranger (a taller track would make the launcher row tall too), and shown
 * again afterwards if this mod hid it. Arranger only: if the arranger isn't focused, nothing happens.
 * Only the clip lane's height changes (HeightFit), never an automation lane; Bitwig's own lane height actions are
 * not used, they act on whatever lane is selected. While zoomed, the zoom follows the selected clips
 * (SelectionFollower). Names are Bitwig 6.1.7 (macOS).
 */
public final class ZoomToggleActions implements ActionProvider {
    private static final Bml.Mod MOD = Bml.mod("zoom-toggle");

    /** How much of the visible arranger height the zoomed clip fills (1 = all of it). The width is always full. */
    static final double HEIGHT_SHARE = 0.5;

    private static boolean zoomed = false;
    private static boolean launcherHiddenByUs = false;

    @Override
    public void declare(Actions actions) {
        actions.action("zoom_toggle_fit", "Zoom to Fit Selection (Toggle)")
               .category("arranger")
               .onRun(context -> toggle());
    }

    private static void toggle() {
        try {
            var window = Hvv.mEL().LRq();
            var focused = window == null ? null : window.Sc3();
            if (focused == null) {
                return;
            }
            // Arranger only: the arranger panel must be around the focused widget (not the clip editor).
            aCZ arranger = (aCZ) focused.byf(aCZ.class);
            if (arranger == null) {
                return;
            }
            aZJ view = arrangerView(arranger);
            if (view == null) {
                return;
            }
            if (LastPress.inAutomationLane(view)) {
                return;                      // working in automation: the key leaves everything as it is
            }
            if (zoomed) {
                zoomOut(view);
            } else {
                zoomIn(view);
            }
        } catch (Throwable failure) {
            MOD.log("zoom toggle failed", failure);
        }
    }

    private static void zoomIn(aZJ view) {
        List<Object> clipTracks = SelectionFollower.selectedClipTracks(view);
        if (clipTracks == null || clipTracks.isEmpty()) {
            log("zoom in: no clip selected, nothing done", null);
            return;
        }
        if (view.waK()) {
            view.Bqk(false);                 // hide the clip launcher while zoomed
            launcherHiddenByUs = true;
        }
        if (!SelectionFollower.fit(view, clipTracks)) {
            log("zoom in: the clip lane wasn't found, nothing done", null);
            showLauncher(view);
            return;
        }
        if (!TimeFit.fit(view)) {
            log("zoom in: the time axis wasn't found, only the height was zoomed", null);
        }
        SelectionFollower.start(view, clipTracks); // from now on the zoom follows the selected clips
        zoomed = true;
    }

    private static void zoomOut(aZJ view) {
        zoomed = false;                      // first, so a failure below can't leave the key stuck
        SelectionFollower.stop();
        if (!SelectionFollower.release(view)) {
            log("zoom out: the clip lane wasn't found, height not restored", null);
        }
        showLauncher(view);                  // before the time zoom: TimeFit waits for the new width
        TimeFit.restore(view);
    }

    private static void showLauncher(aZJ view) {
        if (launcherHiddenByUs) {
            view.Bqk(true);
            launcherHiddenByUs = false;
        }
    }

    private static aZJ arrangerView(aCZ arranger) {
        aZQ holder = arranger.iOJ();
        return holder != null && holder.vTn() ? holder.dNa() : null;
    }

    static void log(String what, Throwable failure) {
        if (failure == null) {
            MOD.log(what);
        } else {
            MOD.log(what, failure);
        }
    }
}
