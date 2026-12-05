package bitwigmods.zoomtoclips;

import java.util.List;

/**
 * Which time range to show so all arranger clips fill the arranger (no Bitwig classes, so it can be tested).
 *
 * The range runs from the project start (beat 0) to the end of the clip that ends last. It is handed to
 * Bitwig's own "zoom to range" (6.1.7: dUD.beI(start, end), the one its "zoom to selection" uses), which
 * keeps a fixed margin in pixels on each side (dxM.BBg() left, dxM.unz() right; 16 logical pixels in the
 * arranger) and fits the range into the rest:
 *     zoom (time per pixel) = (end - start) / (viewport - left - right)
 *     the range's start sits "left" pixels from the left edge.
 * So the left gap is Bitwig's margin (about 1 % of a normal arranger). On the right we want a bit more
 * room (rightShare of the width, e.g. 6 %), so the end of the range is pushed out by "extra":
 *     right gap in pixels = right + extra / zoom = rightShare * viewport
 * Solved for extra (L = range length, V = viewport, a = left, b = right, r = rightShare):
 *     extra = L * (r*V - b) / (V - a - r*V)
 * Times are Bitwig's arranger time (beats), widths are pixels.
 */
final class ClipRange {
    /** The project start in arranger time (bar 1 = beat 0). */
    static final double PROJECT_START = 0.0;

    private ClipRange() {
    }

    /** The latest of the clip ends, or NaN if there is none (no clips, or only broken numbers). */
    static double latestEnd(List<Double> clipEnds) {
        double latest = Double.NaN;
        for (Double end : clipEnds) {
            if (end != null && Double.isFinite(end) && !(end <= latest)) { // !(<=) also takes the first one (NaN)
                latest = end;
            }
        }
        return latest;
    }

    /**
     * The range {start, end} to zoom to, or null if there is nothing sensible to do
     * (no clip after the start, unknown width, broken numbers).
     */
    static double[] rangeFor(double start, double end, long viewport, int leftMargin, int rightMargin,
                             double rightShare) {
        double length = end - start;
        if (!Double.isFinite(start) || !Double.isFinite(end) || !(length > 0) || viewport <= 0) {
            return null;
        }
        double extra = 0;
        double wantedRight = rightShare * viewport;          // the right gap we want, in pixels
        double rest = viewport - leftMargin - wantedRight;   // pixels left for the range itself
        if (wantedRight > rightMargin && rest > 0) {         // otherwise Bitwig's own margin is enough
            extra = length * (wantedRight - rightMargin) / rest;
        }
        return new double[] {start, end + extra};
    }
}
