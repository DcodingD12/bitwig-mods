package bitwigmods.zoomtoggle;

import bitwig.obf.dtt; // a mouse event
import bitwig.obf.dwF; // a widget
import bml.api.Arg;
import bml.api.At;
import bml.api.Hook;

/** Notes where the mouse was last pressed (LastPress), so the key can ignore automation lanes. */
public final class ZoomToggleHooks {
    private ZoomToggleHooks() {
    }

    // dwF.Anf(event): Bitwig notes the widget a mouse button was pressed on. Runs once per press.
    // jQ_ = that widget, SQL = the vertical position inside it.
    @Hook(id = "remember-mouse-press", target = dwF.class, method = "Anf(Ldtt;)V", at = At.ENTRY)
    public static void mousePressed(@Arg(0) dtt event) {
        try {
            if (event != null) {
                LastPress.note(event.jQ_(), event.SQL());
            }
        } catch (Throwable failure) {
            LastPress.note(null, 0); // never break clicking
        }
    }
}
