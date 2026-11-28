package bitwigmods.zoomtoggle;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Run: sh tools/test-java.sh zoom-toggle   (prints HEIGHTFIT_TESTS_OK or fails) */
public final class HeightFitTest {
    private static int failures = 0;

    /** Rows with Bitwig's step of 20 and a minimum and maximum height. */
    private static final class Fake implements HeightFit.Rows<String> {
        long viewport = 700;
        long max = 5000;
        final Map<String, Long> heights = new HashMap<>(Map.of("A", 43L, "B", 63L, "C", 900L));

        public long viewport() {
            return viewport;
        }

        public long height(String track) {
            return heights.getOrDefault(track, 0L);
        }

        public void step(String track, int direction) {
            if (heights.containsKey(track)) {
                heights.put(track, Math.max(25, Math.min(max, heights.get(track) + 20L * direction)));
            }
        }
    }

    public static void main(String[] args) {
        Fake r = new Fake();
        HeightFit<String> f = new HeightFit<>();
        check("fit works", f.fit(List.of("A"), r));
        check("fills, never higher", r.height("A") <= 700 && r.height("A") > 680);
        long fitted = r.height("A");
        f.fit(List.of("A"), r);
        check("fitting again changes nothing", r.height("A") == fitted);

        r.viewport = 400;
        f.fit(List.of("A"), r);
        check("smaller window: row follows", r.height("A") <= 400 && r.height("A") > 380);
        r.viewport = 900;
        f.fit(List.of("A"), r);
        check("bigger window: row follows", r.height("A") <= 900 && r.height("A") > 880);
        f.releaseAll(r);
        check("back to the start height", r.height("A") == 43 && !f.active());

        r.viewport = 700;
        f.fit(List.of("A", "B"), r);
        check("two tracks share the height", r.height("A") + r.height("B") <= 700 && r.height("A") > 330);
        f.fit(List.of("B"), r);
        check("old track back, new one fills", r.height("A") == 43 && r.height("B") > 680 && r.height("B") <= 700);
        f.releaseAll(r);
        check("B back", r.height("B") == 63);

        f.fit(List.of("C"), r);
        check("too high row is made to fit", r.height("C") <= 700 && r.height("C") > 680);
        f.releaseAll(r);
        check("C back", r.height("C") == 900);

        r.max = 300;
        f.fit(List.of("A"), r);
        check("stops at the maximum", r.height("A") == 300);
        f.releaseAll(r);
        check("back after the maximum, not above the start", r.height("A") <= 43 && r.height("A") >= 25);

        check("unknown row: nothing", !new HeightFit<String>().fit(List.of("X"), r));
        r.viewport = 0;
        check("unknown height: nothing", !new HeightFit<String>().fit(List.of("A"), r));

        if (failures > 0) {
            throw new AssertionError(failures + " test(s) failed");
        }
        System.out.println("HEIGHTFIT_TESTS_OK");
    }

    private static void check(String name, boolean ok) {
        if (!ok) {
            failures++;
            System.out.println("FAILED: " + name);
        }
    }
}
