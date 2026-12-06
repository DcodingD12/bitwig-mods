package bitwigmods.browserpreviewvolume;

import bitwig.obf.Aut; // the browser's file preview player (plays the selected sample)
import bitwig.obf.L2; // a channel that has a mixer strip
import bitwig.obf.Vne; // a volume value
import bitwig.obf.Wjm; // the preview player's own track
import bitwig.obf.Wrh; // a value that a knob or slider shows and changes
import bitwig.obf.X1N; // the mixer strip of a channel
import bitwig.obf.aYu; // the preview player's widget
import bitwig.obf.awo; // base of the widgets that show a value
import bitwig.obf.cRj; // gives Bitwig's localized texts
import bitwig.obf.dLW; // a menu being filled
import bitwig.obf.dwF; // a widget
import bitwig.obf.pOC; // a text from Bitwig's language files
import bitwig.obf.n2W; // the part of such a value that can be set
import bitwig.obf.qHD; // the part of the preview player that knows its track
import bitwig.obf.rdi; // the part of a mixer strip that has the volume
import bml.api.Bml;
import com.bitwig.flt.app.Hvv; // the application
import com.bitwig.flt.document.core.iface.WIc; // something that stands for a channel
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Moves the volume slider of the browser's preview player from a MIDI controller.
 *
 * MIDI arrives on the system's MIDI thread (MidiInputs); the value is changed on Bitwig's UI thread,
 * where the slider itself changes it. Fast knob turns are merged: only the newest value is applied.
 */
final class PreviewVolume {
    static final Bml.Mod MOD = Bml.mod("browser-preview-volume");
    private static final int IDLE = -1;

    // The assignment lasts until Bitwig quits and is never stored: every start is blank (user wish).
    private static volatile int learned = CcRule.NONE;
    private static volatile boolean learning = false;
    private static volatile String learnedDevice = "";
    private static final MidiInputs INPUTS = new MidiInputs(PreviewVolume::midi);
    private static volatile boolean listening = false;
    // Every preview player a widget has shown (browser panel, popup browser, ...). Guarded by itself.
    private static final Set<Aut> players = Collections.newSetFromMap(new WeakHashMap<>());
    private static final AtomicInteger pending = new AtomicInteger(IDLE); // CC value waiting for the UI
    private static volatile boolean loggedProblem = false;
    private static volatile boolean loggedNoPlayer = false;
    private static volatile WeakReference<Vne> clicked = new WeakReference<>(null); // slider "Map" was chosen on
    // The prototype writes the first steps after each "Map to Controller" into Bitwig's log.
    private static final int LOG_LINES = 20;
    private static final AtomicInteger midiLines = new AtomicInteger();
    private static final AtomicInteger applyLines = new AtomicInteger();
    private static final AtomicInteger seenWhileLearning = new AtomicInteger();

    private PreviewVolume() {
    }

    static void seen(Aut current) {
        if (current == null) {
            return;
        }
        boolean added;
        synchronized (players) {
            added = players.add(current);
        }
        clicked = new WeakReference<>(null); // another widget shows up: forget the slider clicked before
        loggedNoPlayer = false;
        if (added) {
            MOD.log("preview player connected");
        }
    }

    /**
     * This mod's rows in the preview slider's right-click menu: "Map to Controller" and, with an
     * assignment, "CC77 (Ch. 1)" with its remove button under Bitwig's heading.
     */
    static void addMenuRows(dLW menu, dwF widget) {
        if (!(widget instanceof awo view && view.mYH() instanceof Vne slider) // the volume slider ...
                || widget.byf(aYu.class) == null) {   // ... inside the preview player (byf: it or one around it)
            return;
        }
        if (learning) {
            menu.beI("Stop Mapping", PreviewVolume::stopLearning);
        } else {
            menu.beI("Map to Controller", () -> {
                startLearning(slider);
                ring(widget);
            });
        }
        int key = learned;
        if (key == CcRule.NONE) {
            return;
        }
        Object heading = new pOC(cRj.MgQ, "parameter_context_menu.controller_mappings_title",
                new Object[] {learnedDevice});               // Bitwig's own "Mappings from {0}"
        menu.beI(heading);
        menu.beI(CcRule.label(key), () -> { }, PreviewVolume::forget); // label, click, remove button
    }

    static void startLearning(Vne slider) {
        if (learning) {
            MOD.log("the last wait saw " + seenWhileLearning.get() + " MIDI messages and no control change");
        }
        clicked = new WeakReference<>(slider);
        midiLines.set(0);
        applyLines.set(0);
        seenWhileLearning.set(0);
        learning = true;
        MOD.log("waiting for a control change: move the knob or fader now");
        listen(); // opens the inputs the first time
    }

    /** Opens the MIDI inputs on a thread of its own, so Bitwig's UI never waits for the system. */
    private static void listen() {
        listening = true;
        Thread thread = new Thread(() -> {
            try {
                List<String> problems = new ArrayList<>();
                List<String> names = INPUTS.refresh(problems);
                MOD.log("listening to MIDI inputs: " + names + (problems.isEmpty() ? "" : ", problems: " + problems));
            } catch (Throwable problem) {
                listening = false;
                MOD.log("opening the MIDI inputs failed", problem);
            }
        }, "preview-volume-midi");
        thread.setDaemon(true);
        thread.start();
    }

    private static void stopLearning() {
        learning = false;
        WaitingRing.hide();
        MOD.log("mapping stopped");
    }

    /** Shows the waiting animation; a problem with it must not stop the mapping. */
    private static void ring(dwF slider) {
        try {
            if (learning) {
                WaitingRing.show(slider);
            }
        } catch (Throwable problem) {
            failed("showing the waiting animation failed", problem);
        }
    }

    static void forget() {
        WaitingRing.hide();
        learning = false;
        learned = CcRule.NONE;
        MOD.log("MIDI control forgotten");
    }

    /** One MIDI channel message from an input; called on the system's MIDI thread. */
    private static void midi(String device, int status, int data1, int data2) {
        try {
            handle(device, status, data1, data2);
        } catch (Throwable problem) {
            failed("reading a MIDI message failed", problem);
        }
    }

    private static synchronized void handle(String device, int status, int data1, int data2) {
        if (learning) {
            seenWhileLearning.incrementAndGet();
            if (midiLines.getAndIncrement() < LOG_LINES) {
                MOD.log("MIDI from \"" + device + "\": status " + status + ", data " + data1 + " " + data2);
            }
        }
        int key = CcRule.key(status, data1);
        if (key == CcRule.NONE) {
            return;
        }
        if (learning) {
            learning = false;
            learned = key;
            learnedDevice = device;
            MOD.log("learned " + CcRule.describe(key) + " from \"" + device + "\"");
            Hvv.mEL().asyncExec(WaitingRing::hide); // run on the UI thread
        }
        if (key != learned || !device.equals(learnedDevice)) {
            return;
        }
        if (pending.getAndSet(data2) == IDLE) {
            Hvv.mEL().asyncExec(PreviewVolume::apply); // run on the UI thread
        }
    }

    private static void apply() {
        int data2 = pending.getAndSet(IDLE);
        if (data2 == IDLE) {
            return;
        }
        try {
            // The slider "Map to Controller" was chosen on, and the one of every preview player: which
            // of them is on screen is not known, so all follow the controller.
            Set<Vne> volumes = Collections.newSetFromMap(new IdentityHashMap<>());
            Vne chosen = clicked.get();
            if (chosen != null) {
                volumes.add(chosen);
            }
            List<Aut> shown;
            synchronized (players) {
                shown = new ArrayList<>(players);
            }
            for (Aut each : shown) {
                Vne volume = volumeOf(each);
                if (volume != null) {
                    volumes.add(volume);
                }
            }
            if (volumes.isEmpty()) {
                if (!loggedNoPlayer) {
                    loggedNoPlayer = true;
                    MOD.log("no preview player yet: select a sample in the browser once");
                }
                return;
            }
            boolean log = applyLines.getAndIncrement() < LOG_LINES;
            for (Vne volume : volumes) {
                set((Wrh) volume, CcRule.position(data2));
            }
            if (log) {
                MOD.log("set from " + data2 + " on " + volumes.size() + " slider(s)");
            }
        } catch (Throwable problem) {
            failed("setting the preview volume failed", problem);
        }
    }

    private static void set(Wrh value, double position) {
        // Touch and release (as Bitwig's manual-mapping knob) are only a nicety: in Bitwig 6.1.10 "touch"
        // throws a NullPointerException for this value, so the value is set even when they fail.
        boolean touched = false;
        try {
            value.beI(false, true);                         // touch
            touched = true;
        } catch (Throwable problem) {
            failed("touching the preview volume failed (value is set anyway)", problem);
        }
        try {
            ((n2W) value).MgQ(position);                    // set the position 0..1
        } finally {
            if (touched) {
                try {
                    value.Gef(false, true);                 // release
                } catch (Throwable problem) {
                    failed("releasing the preview volume failed", problem);
                }
            }
        }
    }

    /** The volume of a preview player, or null. */
    private static Vne volumeOf(Aut current) {
        Wjm track = ((qHD) current).fmw();                  // the same way the slider finds its value:
        L2 channel = (L2) ((WIc) track).np2();              // player -> track -> channel
        X1N strip = channel.xDy();                          // -> mixer strip
        return ((rdi) strip).unz();                         // -> volume
    }

    static void failed(String what, Throwable problem) {
        if (!loggedProblem) {
            loggedProblem = true;
            MOD.log(what, problem);
        }
    }
}
