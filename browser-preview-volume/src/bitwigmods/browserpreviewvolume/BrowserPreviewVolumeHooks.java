package bitwigmods.browserpreviewvolume;

import bitwig.obf.Aut; // the browser's file preview player
import bitwig.obf.aYu; // the preview player's widget: play, stop, volume slider, waveform
import bitwig.obf.awj; // builds the controller and modulation part of a parameter's right-click menu
import bitwig.obf.dLW; // a menu being filled
import bitwig.obf.dwF; // a widget
import bml.api.Arg;
import bml.api.At;
import bml.api.Hook;

/**
 * Browser: Preview Volume (prototype). One hook notes which preview players the widgets show, two add
 * this mod's rows to the slider's right-click menu. MIDI is read by MidiInputs, without a hook.
 *
 * Names are Bitwig 6.1.7 (macOS).
 */
public final class BrowserPreviewVolumeHooks {
    // The widget the parameter menu is being built for (set and used on the same thread, right after).
    private static final ThreadLocal<dwF> MENU_WIDGET = new ThreadLocal<>();

    private BrowserPreviewVolumeHooks() {
    }

    // aYu.sCA(Aut): the widget is connected to a preview player.
    @Hook(id = "preview-player-shown", target = aYu.class, method = "sCA(LAut;)V", at = At.ENTRY)
    public static void previewPlayerShown(@Arg(0) Aut player) {
        try {
            PreviewVolume.seen(player);
        } catch (Throwable problem) {
            PreviewVolume.failed("noting the preview player failed", problem);
        }
    }

    // awj.beI(menu, widget): Bitwig starts to fill a parameter menu.
    @Hook(id = "parameter-menu-widget", target = awj.class, method = "beI(LdLW;LdwF;)V", at = At.ENTRY)
    public static void parameterMenuStarts(@Arg(1) dwF widget) {
        MENU_WIDGET.set(widget);
    }

    // awj.MgQ(menu): Bitwig's "Mappings from <controller>" sections come next. Our rows go right before
    // them, so they follow "Set To Default". (Framework: Actions and Menus only adds at the bottom.)
    @Hook(id = "parameter-menu-mappings", target = awj.class, method = "MgQ(LdLW;)V", at = At.ENTRY)
    public static void mappingSections(@Arg(0) dLW menu) {
        dwF widget = MENU_WIDGET.get();
        MENU_WIDGET.remove();
        try {
            PreviewVolume.addMenuRows(menu, widget);
        } catch (Throwable problem) {
            PreviewVolume.failed("adding the rows to the menu failed", problem);
        }
    }
}
