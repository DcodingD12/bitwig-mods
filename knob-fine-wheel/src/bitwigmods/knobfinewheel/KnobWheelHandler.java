package bitwigmods.knobfinewheel;

import bitwig.obf.Wrh; // a value that a knob shows and changes (for example a plug-in parameter)
import bitwig.obf.awo; // base of the widgets that show such a value
import bitwig.obf.dLl; // a wheel event for a widget (amount, units, modifiers)
import bitwig.obf.dLm; // a second kind of gesture event; the default handling turns it into wheel events
import bitwig.obf.dty; // a wheel handler: gets the wheel events of one gesture
import bitwig.obf.dwF; // a widget
import bitwig.obf.eqI; // the units of a wheel event: notches or pixels

/**
 * Gets the wheel events while the mouse is over a knob. The handler belongs to the knob itself:
 * Bitwig keeps it only while the mouse stays on the knob, so leaving the knob scrolls the list again.
 *
 * Each event changes the value the same way a hardware controller does: touch, add a share of the
 * full range, release. Runs on Bitwig's event thread. Names are Bitwig 6.1.7 (macOS).
 */
final class KnobWheelHandler extends dty {
    private final awo view;
    private final boolean wholeSteps;      // whole-number value: one step per notch
    private final StepCounter steps = new StepCounter();

    KnobWheelHandler(dwF knob, awo view, boolean wholeSteps) {
        super(knob);
        this.view = view;
        this.wholeSteps = wholeSteps;
    }

    // dty.beI(dLl): one wheel event of the gesture.
    @Override
    public void beI(dLl event) {
        try {
            Wrh value = view.mYH();            // the value behind the knob right now
            if (value == null || view.dYz()) { // dYz() = the knob is in a modulation assign state
                return;
            }
            int amount = event.beI();                    // signed amount
            boolean inPixels = event.Gef() != eqI.beI;   // eqI.beI = notches, otherwise pixels
            if (wholeSteps) {
                // A whole-number value moves one step per call; only the sign of the change counts.
                int count = steps.add(WheelStep.notches(amount, inPixels));
                for (int i = 0; i < Math.abs(count); i++) {
                    apply(value, Math.signum(count));
                }
            } else {
                double change = WheelStep.change(amount, inPixels, event.ymo().beI()); // beI() = Shift
                if (change != 0.0) {
                    apply(value, change);
                }
            }
        } catch (Throwable problem) {
            KnobFineWheelHooks.failed("changing the value failed", problem);
        }
    }

    private static void apply(Wrh value, double change) {
        value.beI(false, true);            // touch (same arguments as Bitwig's manual-mapping knob)
        try {
            value.BBg(change);             // add to the normalized value (0..1), Bitwig clamps it
        } finally {
            value.Gef(false, true);        // release
        }
    }

    // dty.beI(dLm): ignored, only the wheel should change values.
    @Override
    public void beI(dLm event) {
    }
}
