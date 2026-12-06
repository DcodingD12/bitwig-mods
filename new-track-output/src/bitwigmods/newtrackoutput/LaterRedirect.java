package bitwigmods.newtrackoutput;

import bitwig.obf.PiT; // a track (its audio channel)
import bitwig.obf.doe; // a callback that runs once per frame, before layout and painting
import bitwig.obf.dre; // one frame's time
import bitwig.obf.dsB; // Bitwig's frame clock

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Tracks that come from another project (a dropped audio file) lose their output when they are put in, and Bitwig
 * links them to this project's master only a moment later. This waits, frame by frame, until the track has an output of this project
 * again (at most about a second), and then hands it over.
 *
 * Names are Bitwig 6.1.7 (macOS).
 */
final class LaterRedirect implements doe {
    private static final int MAX_FRAMES = 90;
    private static final LaterRedirect INSTANCE = new LaterRedirect();
    private static final List<Waiting> WAITING = new ArrayList<>();
    private static dsB clock; // registered only while a track is waiting

    private record Waiting(PiT channel, Predicate<PiT> linked, Consumer<PiT> then, int[] frames) {
    }

    private LaterRedirect() {
    }

    /** Calls then.accept(channel) once linked.test(channel), or after MAX_FRAMES. */
    static void add(PiT channel, Predicate<PiT> linked, Consumer<PiT> then) {
        synchronized (WAITING) {
            WAITING.add(new Waiting(channel, linked, then, new int[1]));
            if (clock == null) {
                clock = dsB.Gef(INSTANCE); // runs aboutToPaint on every frame from now on
            }
        }
    }

    @Override
    public void aboutToPaint(dre frame) {
        List<Waiting> ready = new ArrayList<>();
        synchronized (WAITING) {
            WAITING.removeIf(waiting -> {
                if (waiting.linked().test(waiting.channel()) || ++waiting.frames()[0] >= MAX_FRAMES) {
                    ready.add(waiting);
                    return true;
                }
                return false;
            });
            if (WAITING.isEmpty() && clock != null) {
                try {
                    clock.beI(); // unregister from the frame clock
                } catch (Throwable ignored) {
                    // already gone
                }
                clock = null;
            }
        }
        for (Waiting waiting : ready) { // outside the lock: this changes the document
            waiting.then().accept(waiting.channel());
        }
    }
}
