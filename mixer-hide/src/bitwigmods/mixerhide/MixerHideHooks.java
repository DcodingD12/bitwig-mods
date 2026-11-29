package bitwigmods.mixerhide;

import bitwig.obf.GRp;
import bitwig.obf.KNG;  // a value computed from another value
import bitwig.obf.NVD;  // a change listener
import bitwig.obf.Xyf;
import bitwig.obf.YCD;  // a track (interface)
import bitwig.obf.bCf;  // a list of track widgets (one per mixer section, and in the arranger)
import bitwig.obf.bCg;  // adds the effect track widgets to a list
import bitwig.obf.bCh;  // adds the track widgets to a list
import bitwig.obf.bai;  // the mixer panel
import bitwig.obf.ccS;  // AND of values
import bitwig.obf.dBC;  // a button
import bitwig.obf.dXL;  // a box of widgets
import bitwig.obf.dgR; // a project's undo history
import bitwig.obf.doI;  // binds a widget property to a value
import bitwig.obf.drf;  // Bitwig's UI thread
import bitwig.obf.dwF;  // a widget
import bitwig.obf.m32;  // OR of values
import bitwig.obf.sFY;  // NOT of a value
import bitwig.obf.uB1;  // a value
import bml.api.Arg;
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import bml.api.This;
import com.bitwig.flt.document.core.iface.uVN;
import com.bitwig.flt.document.core.iface.zCn;
import com.bitwig.flt.document.core.master.rMD; // a channel's base class (comment setter PJ3)
import com.bitwig.flt.document.core.master.sJU;
import com.bitwig.ramona.core.m1k;
import com.bitwig.ramona.core.ytz;             // a document object

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;

/**
 * Hides tracks tagged "#mixhide" in the mixer and adds the eye button to the mixer's left icon column.
 * While any track is hidden the button is lit (orange, like Bitwig's active icons) and its eye crossed out.
 *
 * Every mixer section (headers, clip slots, devices, sends, faders, ...) is its own list of track widgets,
 * all subclasses of bCf. The hooks act on every such list whose panel is the mixer (bai), so a whole track
 * column disappears. Arranger lists have another panel and stay as they are.
 *
 * No call that Pinned Tracks replaces is replaced here, so both mods can be on.
 *
 * Names are Bitwig 6.1.7 (macOS).
 */
public final class MixerHideHooks {
    private static final Bml.Mod MOD = Bml.mod("mixer-hide");

    /** Per mixer track widget: its "hidden" value. */
    private static final Map<dwF, uB1> HIDDEN = Collections.synchronizedMap(new WeakHashMap<>());
    private static final ThreadLocal<bai> ICONS_OF = new ThreadLocal<>();
    /** Per mixer panel: its eye button. */
    private static final Map<bai, WeakReference<dBC>> EYES = Collections.synchronizedMap(new WeakHashMap<>());
    private static final AtomicBoolean UPDATE_PENDING = new AtomicBoolean();
    private static final String EYE = "eye.svg"; // an icon Bitwig ships
    // Our own icon (resource "eye_off"), under the name the Actions and Menus framework (0.8.0) serves it
    // to Bitwig's icon loader. It does so because actions in MixerHideActions use it.
    private static final String EYE_OFF = "bml-mod-icons/mixer-hide/eye_off.svg";
    private static volatile Thread silentThread;
    private static final Set<Object> SILENT = Collections.newSetFromMap(new IdentityHashMap<>());
    /** Every undo history that has run Undo or Redo; its field PJ3 is true while it does. */
    private static final Set<dgR> HISTORIES = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static volatile boolean reported;

    private MixerHideHooks() {
    }

    // ---- the track widgets ---------------------------------------------------------------------

    @Hook(id = "track-row", target = bCh.class,
            method = "beI(LdwF;Lcom/bitwig/flt/document/core/iface/zCn;I)V", at = At.ENTRY)
    public static void trackRowAdded(@This bCh adder, @Arg(0) dwF row, @Arg(1) zCn track) {
        try {
            bind(adder.beI, row, track); // beI: the list
        } catch (Throwable t) {
            problem("could not filter a track in the mixer", t);
        }
    }

    @Hook(id = "effect-row", target = bCg.class,
            method = "beI(LdwF;LYCD;I)V", at = At.ENTRY)
    public static void effectRowAdded(@This bCg adder, @Arg(0) dwF row, @Arg(1) YCD track) {
        try {
            bind(adder.beI, row, track);
        } catch (Throwable t) {
            problem("could not filter an effect track in the mixer", t);
        }
    }

    /** Replaces Bitwig's visibility rule "activated OR show deactivated" by "that AND NOT hidden". */
    private static void bind(bCf list, dwF row, Object track) {
        if (list == null || row == null || !(list.QDQ() instanceof bai) || !(track instanceof sJU t)) {
            return;
        }
        uB1 activated = new m32(t.Ml2(), list.sSO().vNR().LRq());
        Function<Object, Object> tagged = comment -> HideRule.isHidden(comment instanceof String s ? s : null);
        uB1 hidden = new KNG(t.GKF(), tagged); // GKF: the track's comment as a value, so it updates live
        doI.beI(row.Afd(), new ccS(activated, new sFY(hidden)), true); // Afd: is_visible; true: replace
        HIDDEN.put(row, hidden);
        hidden.addListener(new NVD() { // hidden or shown: the eye button may change
            @Override
            public void eventOccurred(Object event) {
                updateEyesLater();
            }
        });
        updateEyesLater();
    }

    // bCf.fBD() also sets each track widget's visibility directly (focus mode, deactivated tracks).
    @Hook(id = "row-refresh", target = bCf.class, method = "fBD()V", at = At.BEFORE_RETURN)
    public static void listRefreshed(@This bCf list) {
        try {
            if (!(list.QDQ() instanceof bai)) {
                return;
            }
            updateEyesLater(); // e.g. a hidden track was deleted
            uVN group = list.WYl(); // the group the list shows
            if (group == null) {
                return;
            }
            List<Object> tracks = new ArrayList<>(group.xDy());
            tracks.addAll(group.iUU());
            for (Object track : tracks) {
                dwF row = list.beI((zCn) track);
                uB1 hidden = row == null ? null : HIDDEN.get(row);
                if (hidden != null && Boolean.TRUE.equals(hidden.getValue())) {
                    row.t_(false);
                }
            }
        } catch (Throwable t) {
            problem("could not keep hidden tracks hidden", t);
        }
    }

    // ---- the eye button ------------------------------------------------------------------------

    // bai.rCI() builds the column of small icons left of the mixer.
    @Hook(id = "icons-start", target = bai.class, method = "rCI()LdwF;", at = At.ENTRY)
    public static void iconsStart(@This bai mixer) {
        ICONS_OF.set(mixer);
    }

    @Hook(id = "icons-column", target = bai.class, method = "rCI()LdwF;",
            at = At.REPLACE_CALL, callOwner = dXL.class, call = "unz(I)LdXL;", occurrence = 1)
    public static dXL iconColumn(int spacing) {
        dXL column = dXL.unz(spacing); // what Bitwig does
        bai mixer = ICONS_OF.get();
        ICONS_OF.remove();
        try {
            if (mixer != null) {
                column.IvP(dXL.beI(spacing, new dwF[] {eye(mixer)})); // first row, above Bitwig's icons
            }
        } catch (Throwable t) {
            problem("could not add the eye button", t);
        }
        return column;
    }

    /** Set up like Bitwig's own icon buttons in this column (bai.beI(String, lIU, lIU)). */
    private static dwF eye(bai mixer) {
        dBC button = dBC.E2Q();
        button.Bqk(true);
        button.Bqk(0.5f);
        button.Gef(Xyf.beI);
        button.a_(Xyf.beI);
        button.byf(EYE);
        button.PJ3("Borderless");
        button.sCA((Runnable) () -> {
            try {
                GRp selection = mixer.vlg(); // the mixer's track selection
                MixerHideActions.eyeClicked(selection);
                updateEye(mixer); // at once: the click has just toggled the button's light by itself
                updateEyesLater();
            } catch (Throwable t) {
                MOD.log("the eye button failed", t);
            }
        });
        EYES.put(mixer, new WeakReference<>(button));
        updateEyesLater();
        return button;
    }

    /** Updates the buttons after Bitwig has finished the current change (several requests become one). */
    private static void updateEyesLater() {
        try {
            if (UPDATE_PENDING.compareAndSet(false, true)) {
                drf.EO().asyncExec(() -> {
                    UPDATE_PENDING.set(false);
                    List<bai> mixers;
                    synchronized (EYES) {
                        mixers = new ArrayList<>(EYES.keySet());
                    }
                    mixers.forEach(MixerHideHooks::updateEye);
                });
            }
        } catch (Throwable t) {
            UPDATE_PENDING.set(false);
            problem("could not update the eye button", t);
        }
    }

    /** Lit and crossed out while any track is hidden. */
    private static void updateEye(bai mixer) {
        try {
            WeakReference<dBC> reference = EYES.get(mixer);
            dBC button = reference == null ? null : reference.get();
            if (button == null) {
                return;
            }
            boolean any = MixerHideActions.anyHidden(mixer.vlg());
            button.y3f(any); // "is_selected": Bitwig draws the icon in orange
            button.byf(any ? EYE_OFF : EYE);
        } catch (Throwable t) {
            problem("could not update the eye button", t);
        }
    }

    // ---- hiding is not part of Undo ------------------------------------------------------------
    // 1. While the mod writes a comment, Bitwig's undo history is told not to record exactly these tracks.
    // 2. Undo/Redo of other steps write older comments back. The "#mixhide" tag of such a comment is replaced
    //    by the track's current state, so Cmd+Z never hides or shows a track.
    // No call replaced here is replaced by Track Spacer or Track Height Lock, so they can all be on.
    // All hooks must stay in this one class: BML calls every hook in the manifest's single helper class.

    /** Runs the changes with these tracks left out of Undo (only these, only on this thread). */
    static void runWithoutUndo(Collection<? extends sJU> tracks, Runnable changes) {
        synchronized (SILENT) {
            SILENT.clear();
            SILENT.addAll(tracks);
        }
        silentThread = Thread.currentThread();
        try {
            changes.run();
        } finally {
            silentThread = null;
            synchronized (SILENT) {
                SILENT.clear();
            }
        }
    }

    // dgR.beI(ytz) answers "leave this object out of the history?"; its answer comes from m1k.sCA.
    @Hook(id = "tags-without-undo", target = dgR.class, method = "beI(Lcom/bitwig/ramona/core/ytz;)Z",
            at = At.REPLACE_CALL, callOwner = m1k.class, call = "sCA(Lcom/bitwig/ramona/core/ytz;)Z", occurrence = 1)
    public static boolean leftOut(ytz object) {
        if (silentThread == Thread.currentThread()) {
            synchronized (SILENT) {
                if (SILENT.contains(object)) {
                    return true;
                }
            }
        }
        return m1k.sCA(object); // what Bitwig does
    }

    @Hook(id = "undo-seen", target = dgR.class, method = "LYs()V", at = At.ENTRY)
    public static void undoStarts(@This dgR history) {
        HISTORIES.add(history);
    }

    @Hook(id = "redo-seen", target = dgR.class, method = "mEL()V", at = At.ENTRY)
    public static void redoStarts(@This dgR history) {
        HISTORIES.add(history);
    }

    // rMD.PJ3(String) sets a channel's comment (also for Undo/Redo); gNZ writes it.
    @Hook(id = "undo-keeps-hidden", target = rMD.class, method = "PJ3(Ljava/lang/String;)V",
            at = At.REPLACE_CALL, callOwner = rMD.class, call = "gNZ(Ljava/lang/String;)V", occurrence = 1)
    public static void writeComment(rMD channel, String comment) {
        String written = comment;
        try {
            if (channel instanceof sJU track && replaying()) {
                written = HideRule.keepTag(comment, track.wze()); // wze: the current comment
            }
        } catch (Throwable t) {
            written = comment;
            if (!reported) {
                reported = true;
                MOD.log("could not keep tracks hidden during undo/redo", t);
            }
        }
        channel.gNZ(written); // what Bitwig does
    }

    private static boolean replaying() {
        synchronized (HISTORIES) {
            for (dgR history : HISTORIES) {
                if (history.PJ3) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void problem(String what, Throwable t) {
        if (!reported) {
            reported = true;
            MOD.log(what, t);
        }
    }
}
