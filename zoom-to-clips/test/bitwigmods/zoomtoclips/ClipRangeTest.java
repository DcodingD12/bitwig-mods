package bitwigmods.zoomtoclips;

import java.util.Arrays;
import java.util.List;

/** Run: sh tools/test-java.sh zoom-to-clips   (prints CLIPRANGE_TESTS_OK or fails) */
public final class ClipRangeTest {
    private static int failures = 0;

    public static void main(String[] args) {
        // The user's screenshot: track A's clips end at bar 6 (beat 20), track B's at bar 11 (beat 40).
        check("latest clip end over all tracks", ClipRange.latestEnd(List.of(8.0, 20.0, 12.0, 40.0, 36.0)) == 40.0);
        check("order doesn't matter", ClipRange.latestEnd(List.of(40.0, 8.0, 20.0)) == 40.0);
        check("no clips: NaN", Double.isNaN(ClipRange.latestEnd(List.of())));
        check("broken numbers are skipped", ClipRange.latestEnd(Arrays.asList(null, Double.NaN, 12.0,
                Double.POSITIVE_INFINITY)) == 12.0);

        // Arranger 1500 px wide, Bitwig's margins 16 px, bar 1 to the end of bar 10 (beats 0-40), 6 % on the right.
        double[] r = ClipRange.rangeFor(ClipRange.PROJECT_START, 40, 1500, 16, 16, 0.06);
        check("a range comes back", r != null);
        check("starts at the project start", r[0] == 0);
        check("ends after the last clip", r[1] > 40);
        double[] view = bitwigZoom(r[0], r[1], 1500, 16, 16);
        double zoom = view[1];
        check("left gap = Bitwig's margin (about 1 %)", near((0 - view[0]) / zoom, 16));
        check("right gap = 6 % of the width", near(1500 - (40 - view[0]) / zoom, 90));
        double visibleBars = 1500 * zoom / 4;
        check("about 10.8 bars visible", visibleBars > 10.6 && visibleBars < 10.9);

        // Narrow window: the right gap stays at 6 %.
        double[] narrow = ClipRange.rangeFor(0, 24, 600, 16, 16, 0.06);
        double[] nv = bitwigZoom(narrow[0], narrow[1], 600, 16, 16);
        check("narrow window: right gap 6 %", near(600 - (24 - nv[0]) / nv[1], 36));

        // Bitwig's margin already bigger than the wanted share: no extra room.
        check("small window: Bitwig's margin is enough", ClipRange.rangeFor(0, 16, 200, 16, 16, 0.06)[1] == 16);
        check("share 0: exactly the clips", ClipRange.rangeFor(0, 16, 1500, 16, 16, 0)[1] == 16);

        // Nothing to do.
        check("no clips (NaN end)", ClipRange.rangeFor(0, Double.NaN, 1500, 16, 16, 0.06) == null);
        check("clips only before the start", ClipRange.rangeFor(0, -4, 1500, 16, 16, 0.06) == null);
        check("clip ends at the start", ClipRange.rangeFor(0, 0, 1500, 16, 16, 0.06) == null);
        check("unknown width", ClipRange.rangeFor(0, 40, 0, 16, 16, 0.06) == null);
        check("odd share", ClipRange.rangeFor(0, 40, 20, 16, 16, 0.99)[1] == 40);

        if (failures > 0) {
            throw new AssertionError(failures + " test(s) failed");
        }
        System.out.println("CLIPRANGE_TESTS_OK");
    }

    /**
     * Bitwig's zoom to range as read in its code (6.1.10 dUD.sxw(DD) / dpP.sxw(JDD), 6.1.7 dUD.beI(DD)):
     * zoom = (end - start) / (viewport - left - right); the range start sits "left" pixels from the edge.
     * Returns {time at the left edge, zoom}.
     */
    private static double[] bitwigZoom(double start, double end, long viewport, int left, int right) {
        double zoom = (end - start) / (viewport - left - right);
        return new double[] {start - left * zoom, zoom};
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < 1e-6;
    }

    private static void check(String what, boolean ok) {
        if (!ok) {
            failures++;
            System.out.println("FAILED: " + what);
        }
    }
}
