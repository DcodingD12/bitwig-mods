package bitwigmods.zoomtoggle;

import bitwig.obf.aCZ; // the arranger panel
import bitwig.obf.aZJ; // the arranger view
import bitwig.obf.btR; // one automation lane in the arranger
import bitwig.obf.buZ; // the widget with all track rows
import bitwig.obf.dwF; // a widget
import bitwig.obf.epr; // widget tree helpers
import java.lang.ref.WeakReference;
import java.util.function.Consumer;

/**
 * Was the last mouse press at the height of an automation lane? Then the key does nothing.
 * The clip selection can't tell: the clip stays selected while one works in its automation lane.
 *
 * Decided by position, not by which widget got the press: the pressed point is compared with the top and bottom
 * edge of every shown automation lane. Worked out once per press, with the layout of that moment (before the key
 * changes it). In doubt (nothing pressed, an error) the answer is "no", so the key keeps working on clips.
 * Names are Bitwig 6.1.7 (macOS).
 */
final class LastPress {
    private static WeakReference<dwF> pressed;
    private static double pressedY;
    private static Boolean inAutomation; // the answer for this press, null = not worked out yet

    private LastPress() {
    }

    /** A mouse button went down on this widget, y pixels below its top edge. */
    static void note(dwF widget, double y) {
        pressed = widget == null ? null : new WeakReference<>(widget);
        pressedY = y;
        inAutomation = null;
    }

    static boolean inAutomationLane(aZJ view) {
        if (inAutomation == null) {
            try {
                inAutomation = look(view);
            } catch (Throwable failure) {
                ZoomToggleActions.log("could not check where the mouse was pressed", failure);
                inAutomation = false;
            }
        }
        return inAutomation;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static boolean look(aZJ view) {
        dwF widget = pressed == null ? null : pressed.get();
        // only presses inside the arranger panel count (not the inspector or a toolbar at the same height)
        if (widget == null || !widget.vTn() || widget.byf(aCZ.class) == null) {
            ZoomToggleActions.log("last press: not in the arranger", null);
            return false;
        }
        buZ rows = SelectionFollower.trackRows(view);
        if (rows == null) {
            return false;
        }
        boolean[] found = new boolean[1];
        StringBuilder seen = new StringBuilder();
        Consumer check = candidate -> {
            btR lane = (btR) candidate;
            if (lane.vTn() && lane.Uxd() == widget.Uxd()) { // shown, same window
                double y = epr.Gef(widget, pressedY, lane); // the pressed height, measured from the lane's top
                seen.append(' ').append(Math.round(y)).append('/').append(lane.cBV());
                found[0] |= y >= 0 && y < lane.cBV();
            }
        };
        epr.beI(rows, btR.class, check);
        ZoomToggleActions.log("last press: " + (found[0] ? "automation lane" : "not an automation lane")
                + " (position/height of the shown lanes:" + seen + ")", null);
        return found[0];
    }
}
