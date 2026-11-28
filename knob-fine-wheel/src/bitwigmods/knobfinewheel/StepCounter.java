package bitwigmods.knobfinewheel;

/** Collects wheel movement until a whole notch is reached (pure Java, no Bitwig classes). */
public final class StepCounter {
    private double pending = 0.0;

    /** Adds a movement in notches and returns the whole steps now due (signed). */
    public int add(double notches) {
        if (pending * notches < 0) {
            pending = 0.0; // direction changed: start over, so the knob answers at once
        }
        pending += notches;
        int whole = (int) pending; // towards zero
        pending -= whole;
        return whole;
    }
}
