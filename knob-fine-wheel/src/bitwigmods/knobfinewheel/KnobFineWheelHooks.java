package bitwigmods.knobfinewheel;

import bitwig.obf.Vne; // a volume value (of a track or a chain)
import bitwig.obf.aoS; // the arranger's track volume fader (with level meter)
import bitwig.obf.apC; // a knob on a device panel for a decimal value
import bitwig.obf.apN; // a flat slider for a decimal value (volume, pan and others)
import bitwig.obf.apX; // one knob + name + value entry of the device's parameter list
import bitwig.obf.tQG; // a pan value
import bitwig.obf.aqY; // a knob on a device panel for a whole number
import bitwig.obf.arA; // the mixer's track volume fader (with level meter)
import bitwig.obf.auB; // its base class, which holds the knob
import bitwig.obf.auE; // the round knob drawn inside a list entry
import bitwig.obf.awo; // base of the widgets that show a value
import bitwig.obf.dty; // a wheel handler
import bitwig.obf.dwF; // a widget
import bitwig.obf.eqw; // the modifier keys held during an event
import com.bitwig.base.geom.IqI; // a position
import com.bitwig.base.geom.mLC; // an axis: HORIZONTAL or VERTICAL
import bml.api.Arg;
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import bml.api.This;

/**
 * Devices: Knob Fine Wheel (prototype).
 *
 * Bitwig asks the widgets under the mouse for a wheel handler, the deepest first
 * (dwF.beI(x, y, axis, modifiers)). The knob views have none, so the wheel scrolls.
 * This mod gives them one, but only for the area of the knob or fader itself; everywhere else
 * it answers null, which is what Bitwig answered before.
 *
 * Three kinds of knobs: the entries of the parameter list (apX, plug-ins), and the knobs on
 * Bitwig's own device panels for decimal values (apC) and for whole numbers (aqY).
 * Volume: the faders of the mixer (arA) and the arranger (aoS). Volume and pan: the flat slider
 * (apN), only when it shows one of these two (other sliders stay as before).
 *
 * Names are Bitwig 6.1.7 (macOS).
 */
public final class KnobFineWheelHooks {
    private static final Bml.Mod MOD = Bml.mod("knob-fine-wheel");

    // Log a problem only once, wheel events come many per second.
    private static volatile boolean loggedProblem = false;

    private KnobFineWheelHooks() {
    }

    // dwF.beI(double x, double y, mLC axis, eqw modifiers) -> dty: "your wheel handler at this point?"
    @Hook(id = "knob-wheel", target = apX.class,
            method = "beI(DDLcom/bitwig/base/geom/mLC;Leqw;)Ldty;", at = At.OVERRIDE_INSTEAD)
    public static dty listKnobWheelHandler(@This apX view, @Arg(0) double x, @Arg(1) double y,
            @Arg(2) mLC axis, @Arg(3) eqw modifiers) {
        try {
            // Read through auB, the declaring class, so the field name can be translated for other versions.
            auE knob = ((auB) view).sCA;                      // auB.sCA = the knob widget
            return handlerFor(view, knob, x, y, axis, modifiers, false);
        } catch (Throwable problem) {
            failed("wheel on a list knob failed, the wheel works as before", problem);
            return null;
        }
    }

    @Hook(id = "device-knob-wheel", target = apC.class,
            method = "beI(DDLcom/bitwig/base/geom/mLC;Leqw;)Ldty;", at = At.OVERRIDE_INSTEAD)
    public static dty deviceKnobWheelHandler(@This apC view, @Arg(0) double x, @Arg(1) double y,
            @Arg(2) mLC axis, @Arg(3) eqw modifiers) {
        try {
            return handlerFor(view, view.sCA, x, y, axis, modifiers, false); // apC.sCA = the knob widget
        } catch (Throwable problem) {
            failed("wheel on a device knob failed, the wheel works as before", problem);
            return null;
        }
    }

    @Hook(id = "device-number-knob-wheel", target = aqY.class,
            method = "beI(DDLcom/bitwig/base/geom/mLC;Leqw;)Ldty;", at = At.OVERRIDE_INSTEAD)
    public static dty numberKnobWheelHandler(@This aqY view, @Arg(0) double x, @Arg(1) double y,
            @Arg(2) mLC axis, @Arg(3) eqw modifiers) {
        try {
            return handlerFor(view, view.wGt, x, y, axis, modifiers, true); // aqY.wGt = the knob widget
        } catch (Throwable problem) {
            failed("wheel on a number knob failed, the wheel works as before", problem);
            return null;
        }
    }

    @Hook(id = "arranger-volume-wheel", target = aoS.class,
            method = "beI(DDLcom/bitwig/base/geom/mLC;Leqw;)Ldty;", at = At.OVERRIDE_INSTEAD)
    public static dty arrangerFaderWheelHandler(@This aoS view, @Arg(0) double x, @Arg(1) double y,
            @Arg(2) mLC axis, @Arg(3) eqw modifiers) {
        try {
            return handlerFor(view, view.Bqk, x, y, axis, modifiers, false); // aoS.Bqk = the fader widget
        } catch (Throwable problem) {
            failed("wheel on an arranger fader failed, the wheel works as before", problem);
            return null;
        }
    }

    @Hook(id = "mixer-volume-wheel", target = arA.class,
            method = "beI(DDLcom/bitwig/base/geom/mLC;Leqw;)Ldty;", at = At.OVERRIDE_INSTEAD)
    public static dty mixerFaderWheelHandler(@This arA view, @Arg(0) double x, @Arg(1) double y,
            @Arg(2) mLC axis, @Arg(3) eqw modifiers) {
        try {
            return handlerFor(view, view.Bqk, x, y, axis, modifiers, false); // arA.Bqk = the fader widget
        } catch (Throwable problem) {
            failed("wheel on a mixer fader failed, the wheel works as before", problem);
            return null;
        }
    }

    @Hook(id = "volume-pan-slider-wheel", target = apN.class,
            method = "beI(DDLcom/bitwig/base/geom/mLC;Leqw;)Ldty;", at = At.OVERRIDE_INSTEAD)
    public static dty volumePanSliderWheelHandler(@This apN view, @Arg(0) double x, @Arg(1) double y,
            @Arg(2) mLC axis, @Arg(3) eqw modifiers) {
        try {
            Object value = view.mYH(); // the value behind the slider
            if (!(value instanceof Vne || value instanceof tQG)) { // only volume and pan
                return null;
            }
            return handlerFor(view, view.sCA, x, y, axis, modifiers, false); // apN.sCA = the slider widget
        } catch (Throwable problem) {
            failed("wheel on a volume or pan slider failed, the wheel works as before", problem);
            return null;
        }
    }

    /** A handler if the wheel is ours and the mouse (x, y: relative to the view) is on the knob, else null. */
    private static dty handlerFor(awo view, dwF knob, double x, double y, mLC axis, eqw modifiers,
            boolean wholeSteps) {
        if (axis == null || modifiers == null || knob == null) {
            return null;
        }
        boolean vertical = axis.Gef();                    // mLC.Gef() = is VERTICAL
        boolean otherModifier = modifiers.sCA()           // Ctrl
                || modifiers.MgQ()                        // Cmd
                || modifiers.BBg()                        // Alt
                || modifiers.byf();                       // AltGr
        if (!WheelStep.takesWheel(vertical, modifiers.beI(), otherModifier)) { // beI() = Shift
            return null;
        }
        if (view.mYH() == null || view.dYz()) {
            return null;
        }
        // Move x/y from the view to the knob (kKc() = position in the window).
        IqI knobAt = knob.kKc();
        IqI viewAt = view.kKc();
        double knobX = x - (knobAt.beI() - viewAt.beI()); // IqI.beI() = x, Gef() = y
        double knobY = y - (knobAt.Gef() - viewAt.Gef());
        if (knobX < 0 || knobY < 0 || knobX >= knob.rtK() || knobY >= knob.cBV()) { // width, height
            return null;
        }
        return new KnobWheelHandler(knob, view, wholeSteps);
    }

    static void failed(String what, Throwable problem) {
        if (!loggedProblem) {
            loggedProblem = true;
            MOD.log(what, problem);
        }
    }
}
