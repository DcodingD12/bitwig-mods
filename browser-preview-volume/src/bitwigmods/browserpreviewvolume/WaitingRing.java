package bitwigmods.browserpreviewvolume;

import bitwig.obf.aYu; // the preview player's widget
import bitwig.obf.dJK; // Bitwig's turning ring: "waiting for a controller"
import bitwig.obf.dwF; // a widget
import com.bitwig.base.geom.IqI; // a position

/**
 * Bitwig's own waiting animation on the preview volume slider, while "Map to Controller" waits for a knob.
 * Bitwig draws it only for its own mappings, and the preview player is excluded from those, so this mod
 * places the same widget at the same spot (near the control's upper left corner). The ring animates itself.
 *
 * Only call on Bitwig's UI thread. Names are Bitwig 6.1.7 (macOS).
 */
final class WaitingRing {
    private static dJK ring;
    private static dwF host; // the preview player widget the ring was added to

    private WaitingRing() {
    }

    static void show(dwF slider) {
        hide();
        dwF player = (dwF) slider.byf(aYu.class);   // the preview player around the slider
        if (player == null) {
            return;
        }
        if (player != host) {
            ring = dJK.MvA();                        // Bitwig's factory
            player.IvP(ring);                        // add as a child, drawn on top
            host = player;
        }
        ring.sCA(ring.jzF());                        // its preferred size
        // As Bitwig places it: centred at most 9 px right of and below the control's upper left corner.
        IqI at = slider.kKc();                       // position in the window (a new object)
        IqI playerAt = player.kKc();
        at.beI(-playerAt.MgQ(), -playerAt.Anf());    // beI adds; MgQ, Anf = x, y -> relative to the player
        at.beI(Math.min(9L, slider.rtK() / 2), Math.min(9L, slider.cBV() / 2)); // rtK, cBV = width, height
        at.beI(-ring.rtK() / 2, -ring.cBV() / 2);
        ring.beI(at);                                // move there
        ring.t_(true);                               // visible
    }

    static void hide() {
        if (ring != null) {
            ring.t_(false);
        }
    }
}
