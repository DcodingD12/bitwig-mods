package bitwigmods.knobfinewheel;

/** Pure rules (no Bitwig classes): when the wheel changes a knob, and by how much. */
public final class WheelStep {
    /** Change per mouse wheel notch, as a share of the knob's full range (0.005 = 0.5 %). */
    public static final double NORMAL_STEP = 0.005;
    /** Change per notch while Shift is held (0.001 = 0.1 %). */
    public static final double FINE_STEP = 0.001;
    /** macOS reports the wheel in pixels; Bitwig counts one mouse notch as 15 of them. */
    public static final double PIXELS_PER_NOTCH = 15.0;
    /** Set to true if the direction feels the wrong way round. */
    public static final boolean REVERSE_DIRECTION = false;

    private WheelStep() {
    }

    /**
     * Whether the knob takes the wheel. A horizontal wheel only counts with Shift held,
     * because macOS turns Shift + mouse wheel into horizontal scrolling.
     */
    public static boolean takesWheel(boolean vertical, boolean shift, boolean otherModifier) {
        return !otherModifier && (vertical || shift);
    }

    /** The wheel movement in notches, positive = wheel up. "amount" is Bitwig's (negative = wheel up). */
    public static double notches(int amount, boolean inPixels) {
        double notches = inPixels ? amount / PIXELS_PER_NOTCH : amount;
        return REVERSE_DIRECTION ? notches : -notches;
    }

    /** The value change of a continuous knob for one wheel event. Wheel up raises the value. */
    public static double change(int amount, boolean inPixels, boolean shift) {
        return notches(amount, inPixels) * (shift ? FINE_STEP : NORMAL_STEP);
    }
}
