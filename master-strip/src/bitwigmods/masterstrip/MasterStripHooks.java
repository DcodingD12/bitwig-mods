package bitwigmods.masterstrip;

import bitwig.obf.HLP;  // a size rule of a widget (width: dwF.a_)
import bitwig.obf.Xyf;  // the size rule of Bitwig's small icon buttons
import bitwig.obf.aCZ;  // a window's project view
import bitwig.obf.alC;  // a display profile
import bitwig.obf.alj;  // the layout node of a mixer panel (holds its saved section settings)
import bitwig.obf.alm;  // a mode of a display profile (Arrange, Mix, Edit, ...)
import bitwig.obf.alv;  // a layout node
import bitwig.obf.bBY;  // the empty "add track" area of a track list
import bitwig.obf.bCf;  // a list of track widgets (one per mixer section)
import bitwig.obf.bCg;  // adds the effect track widgets to a track list
import bitwig.obf.bCh;  // adds the track widgets to a track list
import bitwig.obf.bai;  // the mixer panel
import bitwig.obf.cxg;  // an observable list
import bitwig.obf.dBC;  // a button
import bitwig.obf.dXL;  // a box of widgets
import bitwig.obf.dUo;  // a scroll bar
import bitwig.obf.doI;  // binds a widget property to a value
import bitwig.obf.dwF;  // a widget
import bitwig.obf.m32;  // OR of values
import bitwig.obf.wQ1;  // a widget's natural sizes
import bitwig.obf.bEl;  // creates the sections of the mixer's track list column
import bitwig.obf.bxe;  // one channel cell of a mixer section
import bitwig.obf.dAc;  // a widget as content
import bitwig.obf.dLi;  // a running mouse drag
import bitwig.obf.dYP;  // a left/right edge
import bitwig.obf.dYU;  // a box the user can resize by dragging an edge
import bitwig.obf.dYW;  // what a resizable box calls while dragged
import bitwig.obf.dZS;  // a top/bottom edge
import bitwig.obf.ekS;  // a paint (colour)
import bitwig.obf.dXK;  // how a box shares its free space among its widgets
import bitwig.obf.MMx;  // a channel's volume and meter
import bitwig.obf.VPu;  // the volume value
import bitwig.obf.arD;  // the volume fader with its dB scale and meter
import bitwig.obf.awB;  // a level meter with dB scale
import bitwig.obf.bEG;  // the vertical arrangement of a mixer column's sections
import bitwig.obf.drZ;  // widgets that share one size
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import bml.api.Return;
import bml.api.This;
import com.bitwig.flt.document.core.iface.Pb1;
import com.bitwig.flt.document.core.iface.uVN;

import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Shows the master track's mixer channel at the right edge of every Bitwig window, between the toolbar and
 * the bottom bar.
 *
 * The strip is a second instance of Bitwig's mixer panel (bai) whose track lists get no tracks and no effect
 * tracks, so only the master is left. It uses the saved settings of a mixer of the same profile, so the same
 * sections are shown.
 *
 * Names are Bitwig 6.1.7 (macOS).
 */
public final class MasterStripHooks {
    private static final Bml.Mod MOD = Bml.mod("master-strip");
    private static final long GAP_PX = 2L;

    /** The mixer panels this mod built. */
    private static final Set<bai> STRIPS = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    /** Set while this mod builds its mixer panel. */
    private static final ThreadLocal<Boolean> BUILDING = new ThreadLocal<>();
    // The icon (resource "master_strip") under the name Actions and Menus serves it, see MasterStripIcon.
    private static final String ICON = "bml-mod-icons/master-strip/master_strip.svg";
    private static final long BUTTON_GAP_PX = 8L;

    /** Per window: the box around its strip. */
    private static final Map<aCZ, WeakReference<dwF>> BOXES = Collections.synchronizedMap(new WeakHashMap<>());
    /** The buttons of all windows. */
    private static final Set<dBC> BUTTONS = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    /** Whether the strip is shown (all windows; starts shown, not saved). */
    private static volatile boolean shown = true;
    /** The grip above the volume section: drag it up or down. */
    private static final long GRIP_PX = 8L;
    /** Width of the master channel (Bitwig's narrow mixer channel is about half of this; its widest is 341). */
    private static final long CHANNEL_WIDTH_PX = 170L;

    /** Width of the level meter (all its bars together) next to the fader; Bitwig's mixer uses 13. */
    private static final int METER_WIDTH_PX = 40;
    /** Share of the free height the volume section gets against the other sections (Bitwig gives it 2). */
    private static final float FADER_WEIGHT = 100f;
    private static final FaderHeight FADER = new FaderHeight();
    /** Every strip's resizable volume section -> its content box (which carries the height rule). */
    private static final Map<dYU, WeakReference<dXL>> FADERS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile boolean reported;

    private MasterStripHooks() {
    }

    // aCZ.H_ builds a window: toolbar, the display profile's main content (alC.sCA), bottom bar.
    @Hook(id = "window-content", target = aCZ.class, method = "H_()V", at = At.REPLACE_CALL,
            callOwner = alC.class, call = "sCA(LaCZ;)LdwF;", occurrence = 1)
    public static dwF windowContent(alC profile, aCZ window) {
        dwF content = profile.sCA(window); // Bitwig's own
        dwF strip = null;
        try {
            strip = strip(profile, window);
        } catch (Throwable t) {
            problem("could not build the master strip, the window is shown as usual", t);
        }
        if (strip == null) {
            return content;
        }
        dXL box = dXL.BBg(0); // gap and strip, hidden together
        box.sCA(GAP_PX);
        box.IvP(strip);
        box.t_(shown);
        dXL row = dXL.BBg(0); // side by side
        row.IvP(content);
        row.IvP(box);
        BOXES.put(window, new WeakReference<>(box));
        return row;
    }

    // aCZ.frp builds the bottom bar; alC.Gef is its right-hand group of icons. The button goes left of it.
    @Hook(id = "bottom-bar", target = aCZ.class, method = "frp()LdwF;", at = At.REPLACE_CALL,
            callOwner = alC.class, call = "Gef(LaCZ;)LdwF;", occurrence = 1)
    public static dwF rightIcons(alC profile, aCZ window) {
        dwF icons = profile.Gef(window); // Bitwig's own
        dBC button;
        try {
            if (!BOXES.containsKey(window)) {
                return icons; // no strip in this window
            }
            button = button();
        } catch (Throwable t) {
            problem("could not add the master track button", t);
            return icons;
        }
        dXL row = dXL.fpX(); // side by side
        row.unz(0.5f);       // centred in the bar's height, as Bitwig sets its own groups
        row.IvP(button);
        row.sCA(BUTTON_GAP_PX);
        row.IvP(icons);
        return row;
    }

    /** An icon button like Bitwig's own small ones; lit (orange) while the strip is shown. */
    private static dBC button() {
        dBC button = dBC.E2Q();
        button.Bqk(true);
        button.Bqk(0.5f);
        button.Gef(Xyf.beI);
        button.a_(Xyf.beI);
        button.byf(ICON);
        button.PJ3("Borderless");
        button.y3f(shown); // "is_selected"
        button.sCA((Runnable) () -> {
            try {
                toggle();
            } catch (Throwable t) {
                MOD.log("the master track button failed", t);
            }
        });
        BUTTONS.add(button);
        return button;
    }

    private static void toggle() {
        shown = !shown;
        synchronized (BOXES) {
            for (WeakReference<dwF> reference : BOXES.values()) {
                dwF box = reference.get();
                if (box != null) {
                    box.t_(shown);
                }
            }
        }
        synchronized (BUTTONS) {
            for (dBC button : BUTTONS) {
                button.y3f(shown); // the click has already toggled its own light; set it to the real state
            }
        }
    }

    private static dwF strip(alC profile, aCZ window) {
        alj node = mixerNode(profile, window.BEX());
        if (node == null) {
            MOD.log("no mixer in this display profile, no master strip in this window", new IllegalStateException());
            return null;
        }
        uVN project = window.dcC().Anf().vNR().GwM(); // the group the mixer shows: the whole project
        bai panel;
        BUILDING.set(Boolean.TRUE); // the lists built now belong to our panel
        try {
            panel = bai.beI(project, node, window);
        } finally {
            BUILDING.remove();
        }
        STRIPS.add(panel);
        trim(panel);
        tallFader(panel, window);
        dXL column = dXL.sSO();
        column.IvP(panel);
        column.a_(new NaturalWidth()); // only as wide as the master column needs
        return column;
    }

    /**
     * Like REAPER's master track: the strip never shows the clip launcher slots or the separate big meters,
     * whatever the shared mixer settings say, and the volume section gets its own height (see volumeSection).
     */
    private static void tallFader(bai panel, aCZ window) {
        // raV: "clip launcher is visible", ERa: "meters are visible". m32() is an OR of nothing: always "no".
        doI.beI(panel.raV(), new m32(), true); // true: replace the binding to the mixer setting
        doI.beI(panel.ERa(), new m32(), true);
        // Gak: the track lists' column, gNZ: its volume section. Bitwig has given it its own height rule
        // (at most 480 px); the resizable section takes its height from its content instead.
        if (panel.Gak.gNZ instanceof dYU resizer) {
            resizer.Gef(new SectionHeight());
            dXK.beI(resizer, FADER_WEIGHT); // how much of the free height it takes, up to its preferred height
            WeakReference<dXL> content = FADERS.get(resizer);
            dXL box = content == null ? null : content.get();
            if (box != null) {
                box.beI((ekS) window.mum().zzi()); // the grip's colour (a box paints only its own spacers)
            }
        }
    }

    // bEl.iMb() creates the volume section (record/solo/mute, pan, fader and meter) of the track lists' column.
    @Hook(id = "strip-volume-section", target = bEl.class, method = "iMb()LdwF;", at = At.WRAP_RETURN)
    public static dwF volumeSection(@Return dwF volume) {
        if (!Boolean.TRUE.equals(BUILDING.get())) {
            return volume;
        }
        try {
            return resizable(volume);
        } catch (Throwable t) {
            problem("could not make the master fader resizable", t);
            return volume;
        }
    }

    /** [grip, volume section] in a box the user can drag taller or shorter at its top edge. */
    private static dwF resizable(dwF volume) {
        dXL box = dXL.sSO();                  // top to bottom
        box.sCA(GRIP_PX);                     // a fixed spacer = the grip
        volume.Gef(new Stretch());            // fills the rest of the box
        box.IvP(volume);
        box.Gef(new DragRange());

        dYU resizer = dYU.beI(dZS.Gef);       // TOP edge
        resizer.iMb(false);                   // no horizontal resizing
        resizer.beI((float) GRIP_PX);         // the handle covers the grip
        resizer.BCC(false);                   // the dYU's own fixed size stays off: SectionHeight decides, so the
        resizer.GwM(true);                    // section can shrink with the window; the edge can still be dragged
        resizer.Hqm(false);
        resizer.beI(new Drag());
        resizer.beI((dAc) box);
        FADERS.put(resizer, new WeakReference<>(box));
        return resizer;
    }

    /** The user dragged one strip's grip: every window's strip gets the height. */
    private static void setFaderHeight(long wanted) {
        FADER.drag(wanted);
        synchronized (FADERS) {
            for (Map.Entry<dYU, WeakReference<dXL>> entry : FADERS.entrySet()) {
                dXL box = entry.getValue().get();
                if (box != null) {
                    box.Gef(new DragRange()); // new rule objects make Bitwig lay both out again
                    entry.getKey().Gef(new SectionHeight());
                    entry.getKey().BCC(false); // dragging may have switched the fixed size on
                }
            }
        }
    }

    // Bitwig ties the volume sections of both sides of a mixer to one height with a size group; the hidden side
    // would limit ours, so the strip's section never joins it. The 5th of these calls in bEG's build method is the
    // volume section's. (The group's getter, bai.wtb(), has no name in BML's maps for other Bitwig versions.)
    @Hook(id = "strip-own-fader-height", target = bEG.class,
            method = "beI(Lcom/bitwig/flt/document/core/iface/uVN;Lbai;LbEJ;Z)V", at = At.REPLACE_CALL,
            callOwner = drZ.class, call = "beI(LdwF;)V", occurrence = 5)
    public static void joinSizeGroup(drZ group, dwF section) {
        if (!(section instanceof dYU resizer && FADERS.containsKey(resizer))) {
            group.beI(section);
        }
    }

    // bxe wraps each channel cell in a box with the track's own (saved) width, at most as wide as the main mixer
    // shows it. In the strip the cell is used directly, with the strip's width.
    @Hook(id = "strip-channel-width", target = bxe.class,
            method = "beI(Lcom/bitwig/flt/document/core/iface/Pb1;Lbxi;Lbai;Z)V", at = At.REPLACE_CALL,
            callOwner = bxe.class, call = "beI(LdwF;Lcom/bitwig/flt/document/core/iface/Pb1;LdYP;I)LdwF;",
            occurrence = 1)
    public static dwF channelWidth(dwF cell, Pb1 track, dYP edge, int minimum) {
        if (!Boolean.TRUE.equals(BUILDING.get())) {
            return bxe.beI(cell, track, edge, minimum); // Bitwig's own
        }
        cell.a_(new ChannelWidth());
        return cell;
    }

    // arD (the volume fader with its dB scale) gives its level meter a fixed width.
    @Hook(id = "strip-meter-width", target = arD.class,
            method = "Gef(LVPu;LMMx;ZLcom/bitwig/flt/document/core/iface/Pb1;)V", at = At.REPLACE_CALL,
            callOwner = awB.class, call = "MgQ(I)V", occurrence = 1)
    public static void meterWidth(awB meter, int width) {
        meter.MgQ(Boolean.TRUE.equals(BUILDING.get()) ? METER_WIDTH_PX : width);
    }

    /** The layout node of a mixer: the Mix mode's if there is one, else the first of any mode. */
    private static alj mixerNode(alC profile, int windowIndex) {
        alj first = null;
        for (Object entry : profile.nhI()) {
            alm mode = (alm) entry;
            alv node = profile.beI(alj.class, mode, windowIndex);
            if (node instanceof alj mixer) {
                if ("mix".equalsIgnoreCase(mode.Fhl())) {
                    return mixer;
                }
                if (first == null) {
                    first = mixer;
                }
            }
        }
        return first;
    }

    /**
     * Trims a mixer panel around the master: hides the side part in front of the track lists, the "add track"
     * areas and the row of the horizontal scroll bar. The panel is [[side part, track lists], scroll bar row];
     * the lists themselves get no tracks (see addTracks). Done on the
     * finished panel: BML 0.36.0-dev.13 produces an invalid class when the mixer's build method itself is patched.
     */
    private static void trim(bai panel) {
        dwF side = panel.zzi.oRH(); // oRH: parent
        side.t_(false);
        dwF whole = side.oRH().oRH();
        for (Object found : panel.ymo(bBY.class)) { // the lists' "add track" areas (see listRefreshed)
            ((dwF) found).t_(false);
        }
        for (Object found : panel.ymo(dUo.class)) { // all scroll bars inside the panel
            dwF row = ((dwF) found).oRH();
            if (row != null && row.oRH() == whole) {
                row.t_(false);
            }
        }
    }

    // Every mixer section is its own track list (bCf): [tracks, "add track" area, effect tracks] and the master.
    // The strip's lists get neither tracks nor effect tracks, so only the master is left.
    @Hook(id = "strip-without-tracks", target = bCf.class,
            method = "Gef(Lcom/bitwig/flt/document/core/iface/uVN;LaZD;)V", at = At.REPLACE_CALL,
            callOwner = bCh.class, call = "beI(Lcxg;)V", occurrence = 1)
    public static void addTracks(bCh adder, cxg tracks) {
        if (!inStrip(adder.beI)) {
            adder.beI(tracks);
        }
    }

    @Hook(id = "strip-without-effects", target = bCf.class,
            method = "Gef(Lcom/bitwig/flt/document/core/iface/uVN;LaZD;)V", at = At.REPLACE_CALL,
            callOwner = bCg.class, call = "beI(Lcxg;)V", occurrence = 1)
    public static void addEffectTracks(bCg adder, cxg effects) {
        if (!inStrip(adder.beI)) {
            adder.beI(effects);
        }
    }

    // bCf.fBD() shows the "add track" area again on its own.
    @Hook(id = "strip-without-add-area", target = bCf.class, method = "fBD()V", at = At.BEFORE_RETURN)
    public static void listRefreshed(@This bCf list) {
        try {
            if (inStrip(list) && list.wLf != null) {
                list.wLf.t_(false);
            }
        } catch (Throwable t) {
            problem("could not hide the add track area in the master strip", t);
        }
    }

    private static boolean inStrip(bCf list) {
        return list != null && list.QDQ() instanceof bai panel
                && (Boolean.TRUE.equals(BUILDING.get()) || STRIPS.contains(panel));
    }

    /** Smallest, preferred and largest size are all the natural preferred size. */
    static final class NaturalWidth implements HLP {
        @Override
        public long Gef(wQ1 sizes) { // min
            return sizes.Gef();
        }

        @Override
        public long beI(wQ1 sizes) { // preferred
            return sizes.Gef();
        }

        @Override
        public long sCA(wQ1 sizes) { // max
            return sizes.Gef();
        }
    }

    /** As tall as it is given room. */
    static final class Stretch implements HLP {
        @Override
        public long Gef(wQ1 sizes) { // min
            return FaderHeight.MIN_PX - GRIP_PX;
        }

        @Override
        public long beI(wQ1 sizes) { // preferred
            return FaderHeight.MIN_PX - GRIP_PX;
        }

        @Override
        public long sCA(wQ1 sizes) { // max
            return FaderHeight.NO_LIMIT_PX;
        }
    }

    /**
     * Of the resizable box itself (what the channel sees): the dragged height, less if the window is too small.
     */
    static final class SectionHeight implements HLP {
        @Override
        public long Gef(wQ1 sizes) { // min
            return FaderHeight.MIN_PX;
        }

        @Override
        public long beI(wQ1 sizes) { // preferred
            return FADER.preferred();
        }

        @Override
        public long sCA(wQ1 sizes) { // max
            return FADER.preferred();
        }
    }

    /** Of the box's content: the dYU keeps a drag within [min, max] of its content, so the max is open. */
    static final class DragRange implements HLP {
        @Override
        public long Gef(wQ1 sizes) { // min
            return FaderHeight.MIN_PX;
        }

        @Override
        public long beI(wQ1 sizes) { // preferred
            return FADER.preferred();
        }

        @Override
        public long sCA(wQ1 sizes) { // max
            return FaderHeight.NO_LIMIT_PX;
        }
    }

    /** The strip's channel width. */
    static final class ChannelWidth implements HLP {
        private static long width(wQ1 sizes) {
            return Math.max(sizes.beI(), CHANNEL_WIDTH_PX);
        }

        @Override
        public long Gef(wQ1 sizes) { // min
            return width(sizes);
        }

        @Override
        public long beI(wQ1 sizes) { // preferred
            return width(sizes);
        }

        @Override
        public long sCA(wQ1 sizes) { // max
            return width(sizes);
        }
    }

    /** What the section's resizable box calls while the user drags its top edge. */
    static final class Drag implements dYW {
        @Override
        public void beI(long size, dZS edge, dLi drag) {
            try {
                setFaderHeight(size);
            } catch (Throwable t) {
                problem("could not resize the master fader", t);
            }
        }

        @Override
        public void beI(long size, dYP edge, dLi drag) {
            // horizontal resizing is off
        }
    }

    private static void problem(String what, Throwable t) {
        if (!reported) {
            reported = true;
            MOD.log(what, t);
        }
    }
}
