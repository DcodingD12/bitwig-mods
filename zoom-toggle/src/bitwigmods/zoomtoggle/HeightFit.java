package bitwigmods.zoomtoggle;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Fits the tall track rows into the visible arranger (no Bitwig classes, so it can be tested).
 *
 * Bitwig changes a lane height in steps of {@link #STEP}. The tall rows share the visible height; each one gets
 * as many whole steps as fit, so it is never higher than its share (and at most one step lower). A row that is
 * already higher than its share is stepped down. The steps made are remembered per track, and going back undoes
 * exactly those.
 */
final class HeightFit<T> {
    /** Height change of Bitwig's "zoom lane heights" step (6.1.7: buT.beI(int) = height + 20 * direction). */
    static final long STEP = 20;
    /** Safety limit for one adjustment. */
    private static final long MAX_STEPS = 500;

    /** The arranger as HeightFit sees it. */
    interface Rows<T> {
        /** Visible height of the scrolling track list, or 0 if unknown. */
        long viewport();

        /** Current height of this track's clip lane (without automation lanes), or 0 if it isn't shown. */
        long height(T track);

        /** One lane height step on this track: direction +1 taller, -1 smaller. */
        void step(T track, int direction);

        /** Scrolls this track's clip lane into view. */
        default void show(T track) {
        }
    }

    private final Map<T, Integer> made = new LinkedHashMap<>();

    /**
     * Makes exactly these tracks fill the visible arranger; tracks fitted before and not wanted any more
     * go back first. False (and nothing changed) if the visible height or all wanted rows are unknown.
     */
    boolean fit(List<T> wanted, Rows<T> rows) {
        long viewport = rows.viewport();
        List<T> shown = new ArrayList<>();
        for (T track : wanted) {
            if (!shown.contains(track) && rows.height(track) > 0) {
                shown.add(track);
            }
        }
        if (viewport <= 0 || shown.isEmpty()) {
            return false;
        }
        for (T track : new ArrayList<>(made.keySet())) { // shrink first, grow last (the view ends on the new one)
            if (!wanted.contains(track)) {
                release(track, rows);
            }
        }
        long share = viewport / shown.size();
        for (T track : shown) {
            adjust(track, share, rows);
        }
        rows.show(shown.get(shown.size() - 1));
        return true;
    }

    /** Takes all fitted tracks back to where they were. */
    void releaseAll(Rows<T> rows) {
        for (T track : new ArrayList<>(made.keySet())) {
            release(track, rows);
        }
    }

    /** True while at least one track is higher or lower than before because of us. */
    boolean active() {
        return !made.isEmpty();
    }

    void clear() {
        made.clear();
    }

    private void adjust(T track, long share, Rows<T> rows) {
        long before = rows.height(track);
        long steps = Math.max(-MAX_STEPS, Math.min(MAX_STEPS, Math.floorDiv(share - before, STEP)));
        if (steps == 0) {
            return;
        }
        int direction = steps > 0 ? 1 : -1;
        long count = Math.abs(steps);
        for (long i = 0; i < count; i++) {
            rows.step(track, direction);
        }
        long moved = Math.abs(rows.height(track) - before);
        if (moved > 0 && moved < count * STEP) {
            count = (moved + STEP - 1) / STEP; // Bitwig stopped at its minimum or maximum height
        }
        int total = made.getOrDefault(track, 0) + (int) (direction * count);
        if (total == 0) {
            made.remove(track);
        } else {
            made.put(track, total);
        }
    }

    private void release(T track, Rows<T> rows) {
        Integer steps = made.remove(track);
        if (steps == null) {
            return;
        }
        for (int i = 0; i < Math.abs(steps); i++) {
            rows.step(track, steps > 0 ? -1 : 1);
        }
    }
}
