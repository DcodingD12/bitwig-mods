package bitwigmods.pinnedtracks;

import bitwig.obf.KNG;  // a yes/no value computed from another value (here: "comment contains #pin")
import bitwig.obf.SZB;  // a colour (r, g, b, alpha)
import bitwig.obf.YCD;  // a (non-group) track, as the UI sees it
import bitwig.obf.Dix;  // a fixed-size layout hint (used for the launcher's scene scroller)
import bitwig.obf.NKg;  // a layout hint Bitwig gives the launcher lists
import bitwig.obf.aGa;  // arranger column: clip launcher slots
import bitwig.obf.aGf;  // arranger column: launcher controls
import bitwig.obf.aGj;  // base of every arranger column: builds [ruler, Global row, track list, footer]
import bitwig.obf.aGm;  // arranger column: timeline (clips)
import bitwig.obf.aGq;  // arranger column: track headers
import bitwig.obf.aZD;  // base of the arranger panel (theme colours of its columns)
import bitwig.obf.aZJ;  // the arranger panel
import bitwig.obf.bBY;  // the empty "add a track" area below the tracks of a list
import bitwig.obf.bCf;  // base of a track list widget (one per group level)
import bitwig.obf.bCh;  // keeps a track list's rows in sync with its tracks
import bitwig.obf.bCs;  // track list of the launcher columns
import bitwig.obf.bDO;  // track list of the launcher's clip slot grid
import bitwig.obf.bdo;  // which part of the launcher column a bCs list shows
import bitwig.obf.OUi;  // where a dragged item would go (drop target info)
import bitwig.obf.aaq;  // what is being dragged
import bitwig.obf.buZ;  // the arranger's track list widget (header column)
import bitwig.obf.ccS;  // yes/no: ALL of its values are yes
import com.bitwig.flt.document.core.iface.clipboard.track.TrackInsertionPoint; // where dragged tracks would go
import bitwig.obf.dKT;  // a drag position
import bitwig.obf.dKY;  // a drop
import bitwig.obf.dKk;  // Bitwig's drag & drop session (asks the widget under the mouse where to drop)
import bitwig.obf.dKm;  // a widget that accepts drops (track lists do)
import bitwig.obf.ila;  // drag & drop feedback
import bitwig.obf.dVg;  // a scroll view
import bitwig.obf.dXL;  // a box that stacks widgets
import bitwig.obf.doI;  // widget base; doI.beI(property, value) binds a property to a value
import bitwig.obf.dwF;  // a widget
import bitwig.obf.egG;  // a theme colour
import bitwig.obf.ekS;  // what a box takes as its background
import bitwig.obf.epr;  // widget tree search
import bitwig.obf.m32;  // yes/no: ANY of its values is yes
import bitwig.obf.sFY;  // yes/no: NOT its value
import bitwig.obf.twa;  // a test for the widget tree search
import bitwig.obf.uB1;  // a value (observable)
import bitwig.obf.UXW;  // which part of a track list an insertion point is in (main tracks, effects, ...)
import bitwig.obf.dAc;  // something a widget can hold as its content
import bitwig.obf.dLi;  // a resize drag's details
import bitwig.obf.dUD;  // a scroll model (offset, size)
import bitwig.obf.dVI;  // what a scroll view takes as its model
import bitwig.obf.dYP;  // horizontal resize edge
import bitwig.obf.dYU;  // a box the user can resize by dragging its edge (like a track's lower edge)
import bitwig.obf.dYW;  // what a dYU tells when the user drags its edge
import bitwig.obf.dZS;  // vertical resize edge (OFF / TOP / BOTTOM)
import bitwig.obf.doe;  // a callback that runs once per frame, before layout and painting
import bitwig.obf.dre;  // one frame's time
import bitwig.obf.dsB;  // Bitwig's frame clock
import bitwig.obf.dUo;  // a visible scroll bar (aZJ builds the arranger's vertical one)
import bitwig.obf.dZl;  // a spacer in a box (min / max size)
import bitwig.obf.dZo;  // an overlay box (children on top of each other; Bitwig lays its scroll bar over the columns with it)
import com.bitwig.base.geom.JDx; // alignment (Bitwig aligns its scroll bar with JDx.Gef)
import bitwig.obf.HLP;  // a size hint (min / preferred / max)
import bitwig.obf.NVD;  // a change listener
import bitwig.obf.wQ1;  // a widget's natural sizes, given to a size hint
import com.bitwig.base.geom.mLC; // an axis (Gef = vertical)
import com.bitwig.base.geom.uXa; // a rectangle: uXa(x, y, w, h); MgQ() x, BBg() y, unz() w, Anf() h
import com.bitwig.base.geom.IqI; // a point: MgQ() x, Anf() y
import com.bitwig.flt.document.core.iface.clipboard.track.PPR; // dragged/copied tracks (jTs() = the tracks)
import bml.api.Arg;
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import bml.api.This;
import com.bitwig.flt.document.core.iface.uVN; // a group track, as the UI sees it (also the project's top level)
import com.bitwig.flt.document.core.iface.zCn; // a track or group track, as the UI sees it
import com.bitwig.flt.document.core.master.sJU; // a track (channel) in the document
import com.bitwig.flt.widget.core.timeline.ju1; // base of Bitwig's timeline widgets (grid line colour)
import com.bitwig.ramona.core.EO; // a property of a document object (here: a row's "visible")

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Function;

/**
 * Arranger: Pinned Tracks. Like Cubase's "Divide Track List": tracks with "#pin" in their comment stay
 * in a fixed area at the top of the arranger, the other tracks scroll below it.
 *
 * How (Bitwig 6.1.7 names):
 * - The arranger is made of side-by-side COLUMNS, each an aGj: track headers (aGq), timeline with the clips
 *   (aGm), clip launcher slots (aGa) and launcher controls (aGf). Each column stacks (aGj.MgQ) [ruler,
 *   Global row, its own scrolling track list, footer]; all scrolling lists share one vertical scroll model.
 *   The Global row stays fixed above the scrolling list. In EVERY column a second track list (built with the
 *   column's own builder kwH(), so the same widgets Bitwig uses) is put between the Global row and the
 *   scrolling list: the PINNED list. Below it sits a thin divider in the colour of the timeline's bar lines.
 *   (0.1.0-dev.1 did this only in the header column: the timeline of pinned tracks still scrolled.)
 * - Every track row's visibility is bound by Bitwig to "track active OR show deactivated tracks"
 *   (bCh.beI(zCn)). For the top level of both lists this rule gets one more condition:
 *   pinned list: AND "#pin in the comment"; scrolling list: AND NOT "#pin in the comment".
 *   The condition is a live value on the comment, so pinning/unpinning (also Undo) shows at once.
 *   Hidden rows take no space. Tracks inside groups follow their group (only top-level tracks/groups pin).
 * - The pinned list has no effect tracks, no master track and no "add track" area.
 * - The pinned area (list + divider) is only shown while at least one of its rows is shown.
 * - "Find the row of this track" (aGq.beI) now prefers a shown row; with two lists the first row found
 *   could be the hidden copy.
 *
 * Every hook falls back to Bitwig's own behaviour if anything fails (logged once).
 */
public final class PinnedTracksHooks {
    private static final Bml.Mod MOD = Bml.mod("pinned-tracks");
    private static volatile boolean loggedProblem = false;

    /** Height of the divider line right below the last pinned track, in Bitwig's logical pixels. */
    static final long DIVIDER_PX = 2L;
    /** Height of the empty gap below that line, before the scrolling tracks, in logical pixels. Change freely. */
    static final long GAP_PX = 20L;
    /** The pinned area can't be dragged smaller than this (line + gap + a bit of a track), logical pixels. */
    static final long MIN_AREA_PX = DIVIDER_PX + GAP_PX + 12L;
    /**
     * Height of the drag handle at the area's lower edge = line + gap, so dragging anywhere on the line or the gap
     * resizes the area. 0.2.0-dev.1 used 5 px (as a track): checked with Bitwig's classes, only the bottom 5 px of the
     * gap responded, and the visible boundary right under the last track is that track's own resize edge.
     */
    static final float HANDLE_PX = DIVIDER_PX + GAP_PX;

    private PinnedTracksHooks() {
    }

    // ---- which list is which -------------------------------------------------------------------

    enum Role { MAIN, PINNED }

    /** What we know about one of the two top-level track lists of an arranger view. */
    static final class ListInfo {
        final Role role;
        /** PINNED only: "any pinned row is shown" (OR of the rows' visibility values). */
        final m32 anyShown;
        /** PINNED only: each row's visibility value, to take it out of anyShown when the row goes. */
        final Map<dwF, uB1> rows = new WeakHashMap<>();
        /** MAIN only: switched on (a "yes" value added) if the pinned area could not be built: show every track here. */
        final m32 showAll;
        /** PINNED only: the panel's pinned areas (set when this column's area is built). */
        volatile Area area;

        ListInfo(Role role) {
            this.role = role;
            this.anyShown = role == Role.PINNED ? new m32() : null;
            this.showAll = role == Role.MAIN ? new m32() : null;
        }
    }

    /** The arranger view being built right now (only during aGj.MgQ, on the UI thread). */
    private static final class Build {
        final uVN root;     // the project's top level the view shows
        final aZJ panel;
        final aGj view;
        final ListInfo main;                               // this column's scrolling list(s), shared per column
        final ListInfo pinned = new ListInfo(Role.PINNED); // this column's pinned list(s)
        ListInfo building;  // set while one of the two is being built (kwH)
        dwF pinnedContent;  // the pinned list(s) as built by the column, until the area is added
        bCf firstPinned;    // one of this column's pinned top-level lists (for drop positions)
        final Build outer;  // a column build this one runs inside of (normally null), restored at the end

        /** view == null: an aGj this mod leaves alone (still pushed, so an outer build isn't lost). */
        Build(uVN root, aZJ panel, aGj view, Build outer) {
            this.root = root;
            this.panel = panel;
            this.view = view;
            this.outer = outer;
            this.main = view == null ? new ListInfo(Role.MAIN) : mainOf(view);
        }
    }

    private static final ThreadLocal<Build> BUILD = new ThreadLocal<>();
    /** Each column's "scrolling list" info, shared by everything Bitwig builds for that column (weak). */
    private static final Map<aGj, ListInfo> MAIN_OF_VIEW = Collections.synchronizedMap(new WeakHashMap<>());

    static ListInfo mainOf(aGj view) {
        synchronized (MAIN_OF_VIEW) {
            return MAIN_OF_VIEW.computeIfAbsent(view, v -> new ListInfo(Role.MAIN));
        }
    }

    /** True for the top-level lists of the pinned areas. */
    static boolean isPinnedList(Object list) {
        if (list instanceof PinDropBox) {
            return true; // the pinned area's own drop target
        }
        ListInfo info = list instanceof bCf l ? LISTS.get(l) : null;
        return info != null && info.role == Role.PINNED;
    }
    /** The two top-level lists of every arranger view (weak: closed views can go). */
    private static final Map<bCf, ListInfo> LISTS = Collections.synchronizedMap(new WeakHashMap<>());
    /** "Add track" areas of pinned lists: always hidden. */
    private static final Set<bBY> HIDDEN_ADD_AREAS = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    /**
     * The role of a track list, or null for every other list (group levels, mixer, other views).
     * A list is recognised while a column builds it (kwH, see buildLists): every list showing the column's
     * root (the project's top level) built then gets that role. Lists of groups inside are left alone.
     */
    static ListInfo infoOf(bCf list) {
        ListInfo info = LISTS.get(list);
        if (info != null) {
            return info;
        }
        Build build = BUILD.get();
        if (build == null || build.view == null || build.building == null || list.WYl() != build.root) { // WYl: the group the list shows
            return null;
        }
        info = build.building;
        LISTS.put(list, info);
        if (info == build.pinned && build.firstPinned == null) {
            build.firstPinned = list;
        }
        return info;
    }

    /** The arranger columns this mod knows how to build twice. */
    static boolean isColumn(aGj view) {
        return view instanceof aGq || view instanceof aGm || view instanceof aGf || view instanceof aGa;
    }

    // ---- 1. the arranger view: remember what is being built, add the pinned area -----------------

    @Hook(id = "view-build-start", target = aGj.class,
            method = "MgQ(Lcom/bitwig/flt/document/core/iface/uVN;LaZJ;)V", at = At.ENTRY)
    public static void viewBuildStart(@This aGj view, @Arg(0) uVN root, @Arg(1) aZJ panel) {
        boolean column = isColumn(view) && root != null && panel != null; // every column of the arranger
        BUILD.set(column ? new Build(root, panel, view, BUILD.get()) : new Build(null, null, null, BUILD.get()));
    }

    @Hook(id = "view-build-end", target = aGj.class,
            method = "MgQ(Lcom/bitwig/flt/document/core/iface/uVN;LaZJ;)V", at = At.BEFORE_RETURN)
    public static void viewBuildEnd(@This aGj view) {
        Build build = BUILD.get();
        if (build != null && build.outer != null) {
            BUILD.set(build.outer);
        } else {
            BUILD.remove();
        }
    }

    // The clip slot column builds Bitwig's own slot grid (bDO, a track list) in aGa.Gef BEFORE aGj.MgQ runs,
    // so it was outside every build and its rows were never filtered (0.1.0-dev.2: empty slot rows of pinned
    // tracks below the others). Now it is built inside a short build of its own as the column's scrolling list.
    private static final ThreadLocal<aGa> SLOTS_VIEW = new ThreadLocal<>();

    @Hook(id = "slot-grid-view", target = aGa.class,
            method = "Gef(Lcom/bitwig/flt/document/core/iface/uVN;LaZJ;)V", at = At.ENTRY)
    public static void slotColumnStart(@This aGa view) {
        SLOTS_VIEW.set(view);
    }

    @Hook(id = "slot-grid-main", target = aGa.class,
            method = "Gef(Lcom/bitwig/flt/document/core/iface/uVN;LaZJ;)V",
            at = At.REPLACE_CALL, callOwner = bDO.class, call = "beI(Lcom/bitwig/flt/document/core/iface/uVN;LaZJ;)LbDO;", occurrence = 1)
    public static bDO buildSlotGrid(uVN root, aZJ panel) {
        aGa view = SLOTS_VIEW.get();
        SLOTS_VIEW.remove();
        if (view == null || root == null || panel == null) {
            return bDO.beI(root, panel); // what Bitwig does
        }
        Build outer = BUILD.get();
        Build build = new Build(root, panel, view, outer);
        build.building = build.main;
        BUILD.set(build);
        try {
            return bDO.beI(root, panel); // what Bitwig does, its rows now know they belong to the scrolling grid
        } finally {
            if (outer != null) {
                BUILD.set(outer);
            } else {
                BUILD.remove();
            }
        }
    }

    // aGj.MgQ calls the column's kwH() once to build its track list (then wraps it in the scroll view).
    // Here the column builds the PINNED list first, then Bitwig's own one (last, so a column that keeps its
    // list in a field, like aGq, keeps Bitwig's). The clip slot column (aGa) can't run kwH() twice (it puts
    // one existing widget into its result), so its pinned copy is built the same way by hand.
    @Hook(id = "column-lists", target = aGj.class,
            method = "MgQ(Lcom/bitwig/flt/document/core/iface/uVN;LaZJ;)V",
            at = At.REPLACE_CALL, callOwner = aGj.class, call = "kwH()LdwF;", occurrence = 1)
    public static dwF buildLists(aGj view) {
        Build build = BUILD.get();
        if (build == null || build.view != view) {
            return view.kwH(); // what Bitwig does
        }
        build.building = build.pinned;
        try {
            build.pinnedContent = view instanceof aGa slots ? launcherSlotsCopy(slots, build) : view.kwH();
        } catch (Throwable t) {
            build.pinnedContent = null;
            problem("could not build the pinned track list, the arranger is shown as usual", t);
        } finally {
            build.building = null;
        }
        build.building = build.main;
        try {
            return view.kwH(); // Bitwig's own list
        } finally {
            build.building = null;
        }
    }

    /**
     * The clip slot column's list like aGa.kwH() builds it: side by side [launcher list (part bdo.beI), 1 px,
     * horizontal scroll view around a clip slot grid, 1 px, launcher list (part bdo.sCA)]. The grid is new
     * (Bitwig's own one stays where it is) and is NOT registered with the column's scene coordinator (bct holds
     * just one grid). Its scene scrolling is bound to the same document value as Bitwig's, so both move together.
     */
    private static dwF launcherSlotsCopy(aGa view, Build build) {
        dXL box = dXL.fpX();                               // side by side
        box.byf(0);
        box.beI((ekS) aZD.Gef(view));
        bCs left = bCs.beI(build.root, build.panel, bdo.beI);
        left.a_(NKg.beI());
        left.unz((ekS) view.mum().rw3());
        box.IvP(left);
        box.sCA(1L);
        bDO grid = bDO.beI(build.root, build.panel);
        dVg scenes = dVg.MgQ(grid);
        scenes.ymo(false);
        scenes.wGt(true);
        scenes.PJ3(false);
        scenes.a_(new Dix(170L));
        box.IvP(scenes);
        box.sCA(1L);
        bCs right = bCs.beI(build.root, build.panel, bdo.sCA);
        right.a_(NKg.beI());
        right.unz((ekS) view.mum().rw3());
        box.IvP(right);
        doI.beI(scenes.qVz().cCV(), view.DIi().BBg());     // scene scroll position, shared with Bitwig's grid
        return box;
    }

    // aGj.MgQ: box5 (top to bottom) gets [Global row, scrolling track list]; the 3rd IvP call adds the
    // scrolling list. The pinned area goes in right before it.
    @Hook(id = "pinned-area", target = aGj.class,
            method = "MgQ(Lcom/bitwig/flt/document/core/iface/uVN;LaZJ;)V",
            at = At.REPLACE_CALL, callOwner = dXL.class, call = "IvP(LdwF;)V", occurrence = 3)
    public static void addTrackList(dXL box, dwF scrollingList) {
        Build build = BUILD.get();
        if (build != null && build.view != null) {
            boolean added = false;
            try {
                if (build.pinnedContent != null) {
                    box.IvP(pinnedArea(build));
                    added = true;
                }
            } catch (Throwable t) {
                problem("could not build the pinned area, the arranger is shown as usual", t);
            }
            if (!added) {
                build.main.showAll.beI((uB1) new ccS()); // AND of nothing = yes: pinned tracks show in the scrolling list again
            }
        }
        box.IvP(withLowerBar(build, scrollingList)); // what Bitwig does
    }

    /** Remembers the timeline column's scrolling list (the lower bar's place is taken from it after layout). */
    private static dwF withLowerBar(Build build, dwF scrollingList) {
        try {
            if (build != null && build.view instanceof aGm) {
                areaOf(build.panel, build.root).lowerScroll = new WeakReference<>(scrollingList);
            }
        } catch (Throwable t) {
            problem("could not remember the lower scroll view", t);
        }
        return scrollingList;
    }

    // aZJ.Gef(uVN, Z, Z, Z, aZQ) lays its vertical scroll bar (dUo, aligned RIGHT) over all columns:
    // dZo.beI(new dwF[] {columns, bar}). Here the bar is replaced by a BarLayer (aligned the same way) that holds
    // the pinned area's bar and Bitwig's own, unchanged bar and places both itself in its layout, with explicit
    // rectangles, as Bitwig's own scroller with scroll bars (dUr.iK_) does: the pinned bar along the timeline
    // column's pinned scroll view, Bitwig's bar along the lower scroll view. Without a shown pinned area, or on any
    // problem, Bitwig's bar gets the layer's full height (its old place). dev.3's spacer column didn't take effect.
    private static final ThreadLocal<aZJ> PANEL_BUILD = new ThreadLocal<>();

    @Hook(id = "panel-build", target = aZJ.class,
            method = "Gef(Lcom/bitwig/flt/document/core/iface/uVN;ZZZLaZQ;)V", at = At.ENTRY)
    public static void panelBuildStart(@This aZJ panel) {
        PANEL_BUILD.set(panel);
    }

    @Hook(id = "scroll-bar-column", target = aZJ.class,
            method = "Gef(Lcom/bitwig/flt/document/core/iface/uVN;ZZZLaZQ;)V",
            at = At.REPLACE_CALL, callOwner = dZo.class, call = "beI([LdwF;)LdZo;", occurrence = 1)
    public static dZo columnsWithBar(dwF[] parts) {
        try {
            aZJ panel = PANEL_BUILD.get();
            PANEL_BUILD.remove();
            Area area = panel == null ? null : AREAS.get(panel);
            if (area != null && parts != null && parts.length == 2 && parts[0] != null && parts[1] != null) {
                dUo pinnedBar = scrollBar(area.model);
                // Bqk(true) as Bitwig's own bar (scrollBar): shown only while the pinned rows don't fit (dUI.IKw: visible size
                // dUD.Gak() < content dUD.LRq()). dVg.iK_ sets content = clamp(visible, content min, content max): with the room
                // below the rows the max is unlimited, so a taller area has content = visible (no bar), and the min is the
                // rows' fixed height, so a smaller area has content > visible (bar). dev.4 had Bqk(false) = always shown.
                BarLayer layer = BarLayer.create(area, parts[0], pinnedBar, parts[1]);
                area.barLayer = new WeakReference<>(layer);
                area.scheduleBars();
                logOnce("bar-layer", "scroll bar layer installed (pinned area bar + the arranger's own bar), panel #"
                        + System.identityHashCode(panel));
                return dZo.beI(new dwF[] {parts[0], layer});
            }
        } catch (Throwable t) {
            problem("could not add the pinned area's scroll bar, the arranger's bar stays as it is", t);
        }
        return dZo.beI(parts); // what Bitwig does
    }

    /** Places the two bars itself (see columnsWithBar). Never lets an exception out of its layout. */
    static final class BarLayer extends dXL {
        private WeakReference<Area> area = new WeakReference<>(null);
        private dwF columns;
        private dwF pinnedBar;
        private dwF bitwigBar;
        private String lastLog = "";
        private int logs;

        static BarLayer create(Area area, dwF columns, dwF pinnedBar, dwF bitwigBar) {
            BarLayer layer = new BarLayer();
            layer.area = new WeakReference<>(area);
            layer.columns = columns;
            layer.pinnedBar = pinnedBar;
            layer.bitwigBar = bitwigBar;
            layer.init();
            return layer;
        }

        private void init() {
            MgQ(mLC.Gef); // top to bottom, as dXL.sSO()
            H_();
            IvP(pinnedBar);
            IvP(bitwigBar);
            beI(JDx.Gef); // aligned RIGHT, as Bitwig's bar in aZJ
        }

        @Override
        public void iK_() { // public: the compile jar makes Bitwig's protected methods public
            super.iK_(); // Bitwig's box layout first (only a starting point)
            long w = rtK(); // rtK: width, cBV: height
            long h = cBV();
            try {
                place(w, h);
            } catch (Throwable t) {
                problem("could not place the scroll bars, the arranger's bar gets its old place", t);
                try {
                    pinnedBar.beI(0L, 0L, 0L, 0L);
                    bitwigBar.beI(0L, 0L, w, h);
                } catch (Throwable ignored) {
                    // nothing more to do
                }
            }
        }

        private void place(long w, long h) {
            Area a = area.get();
            long pinnedY = -1;
            long pinnedH = 0;
            long lowerY = -1;
            if (a != null) {
                dYU resizer = a.pinnedResizer.get();
                dwF pinned = a.pinnedScroll.get();
                dwF lower = a.lowerScroll.get();
                if (resizer != null && pinned != null && lower != null && resizer.KrW()) { // KrW: visible (a pinned row is shown)
                    pinnedY = yIn(columns, pinned);
                    pinnedH = pinned.cBV();
                    lowerY = yIn(columns, lower);
                }
            }
            boolean split = pinnedY >= 0 && pinnedH > 0 && lowerY >= pinnedY + pinnedH && lowerY < h;
            if (split) {
                pinnedBar.beI(0L, pinnedY, w, pinnedH);            // x, y, width, height (as dUr places its bars)
                bitwigBar.beI(0L, lowerY, w, h - lowerY);
            } else {
                pinnedBar.beI(0L, 0L, 0L, 0L);
                bitwigBar.beI(0L, 0L, w, h);                       // Bitwig's bar at its old place
            }
            String line = "scroll bars laid out (layer w=" + w + " h=" + h + "): "
                    + (split ? "pinned bar y=" + pinnedY + " h=" + pinnedH + ", arranger's bar y=" + lowerY + " h=" + (h - lowerY)
                             : "no pinned area shown, arranger's bar full height")
                    + models(a);
            if (!line.equals(lastLog) && logs < 12) {
                lastLog = line;
                logs++;
                logOnce("bars-" + System.identityHashCode(this) + "-" + logs, line);
            }
        }

        private static String models(Area a) {
            try {
                return a == null ? "" : "; pinned model visible/content " + a.model.Gak() + "/" + a.model.LRq();
            } catch (Throwable t) {
                return "";
            }
        }
    }

    /** A size hint that keeps the widget's natural sizes; a new one makes Bitwig lay the widget out again. */
    static final class Natural implements HLP {
        @Override
        public long Gef(wQ1 sizes) { // min
            return sizes.beI();
        }

        @Override
        public long beI(wQ1 sizes) { // preferred
            return sizes.Gef();
        }

        @Override
        public long sCA(wQ1 sizes) { // max
            return sizes.sCA();
        }
    }

    /** y of a widget inside an ancestor (sum of the y positions relative to the parents), or -1 if not inside it. */
    static long yIn(dwF ancestor, dwF widget) {
        long y = 0;
        for (dwF w = widget; w != null; w = w.oRH()) { // oRH: parent
            if (w == ancestor) {
                return y;
            }
            y += w.KLw(); // KLw: y relative to the parent
        }
        return -1;
    }

    /** Lays the bar layer out again on the next few frames (after a change Bitwig lays out the columns first). */
    static final class BarUpdate implements doe {
        private final WeakReference<Area> area;
        private int framesLeft;
        volatile dsB clock;

        BarUpdate(Area area, int frames) {
            this.area = new WeakReference<>(area);
            this.framesLeft = frames;
        }

        @Override
        public void aboutToPaint(dre frame) {
            try {
                Area a = area.get();
                BarLayer layer = a == null ? null : a.barLayer.get();
                if (layer != null) {
                    layer.Gef(new Natural()); // a new hint object: dwF.Gef(HLP) invalidates -> iK_ runs again
                }
            } catch (Throwable t) {
                problem("could not lay out the scroll bars again", t);
            }
            framesLeft--;
            if (framesLeft <= 0 || area.get() == null) {
                try {
                    if (clock != null) {
                        clock.beI(); // unregister
                        clock = null;
                    }
                } catch (Throwable t) {
                    problem("could not stop the frame callback", t);
                }
            }
        }
    }

    /**
     * One column's pinned area (0.2.0):
     *
     *   dYU (resizable at its lower edge)
     *     drop box (accepts drops into the empty space = pin, background "Grey 1" over the gap)
     *       inner box (background = divider colour over the line)
     *         scroll view (own vertical scroll model, shared by the four columns)
     *           the pinned list(s) as built by the column (kwH)
     *         line, DIVIDER_PX
     *       gap, GAP_PX
     *
     * The dYU starts with its natural height (resizing off, "turn on when the user resizes" on, checked with
     * Bitwig's classes: the handle is active and the height is the content's). When the user drags the lower
     * edge (below the gap, so not the last track's own edge), every column's area gets that height; a taller
     * area shows empty space, a smaller one scrolls. A box paints its background only over its spacers (full
     * width), never under its children, so the two nested boxes give the line and the gap their colours.
     */
    private static dwF pinnedArea(Build build) {
        ListInfo info = build.pinned;
        Area area = areaOf(build.panel, build.root);

        // The scroll view's content: the pinned rows + a spacer that may grow without limit. A dVg is never taller than
        // its content's max (dVg.nj_ = child max), and rows have fixed heights, so without it a dragged-taller area kept
        // the line right under the rows and the extra height ended up below the gap (checked with Bitwig's classes).
        dXL rowsAndRoom = dXL.sSO();
        rowsAndRoom.IvP(build.pinnedContent);
        dZl room = rowsAndRoom.sCA(0L);                    // appended (rows stay on top), 0 px at natural height ...
        room.MgQ(1L << 40);                                // ... and can grow: the empty space below the pinned rows
        dVg scroll = dVg.MgQ(rowsAndRoom);                 // like aGj.sCA builds the scrolling list's view
        scroll.wGt(false);                                 // no horizontal scrolling here (the lanes do it)
        scroll.PJ3(true);                                  // vertical scrolling
        scroll.ymo(false);
        scroll.Gef((dVI) area.model);                      // our own model, shared by the four columns
        // Same scroll bar setting as the column's own view (aGj.sCA passes Xit()): only aGq returns true, the base
        // false (probe-checked). Not called directly: Xit() has no row in BML's 6.1.4 name map.
        scroll.Gef(build.view instanceof aGq);

        // dVg draws no scroll bar. The pinned area's bar sits in aZJ's overlay over all columns (see columnsWithBar);
        // its place is taken from this scroll view (timeline column) after layout. dev.2 laid the bars over the timeline
        // column's scroll views, but those sit inside the timeline's horizontal scroll view (MhB, wGt(true)), whose content
        // is laid out wider than the visible part and moved sideways: the bars were outside the visible area.
        boolean ownBar = false;
        if (build.view instanceof aGm) {
            area.pinnedScroll = new WeakReference<>(scroll);
            ownBar = true;
        }
        dXL withLine = dXL.sSO();                          // top to bottom
        withLine.IvP(scroll);
        withLine.sCA(DIVIDER_PX);                          // a fixed spacer = the divider line
        egG colour;
        try {
            colour = dividerColour(build.view);
        } catch (Throwable t) {
            colour = build.view.mum().zzi(); // "Grey 1", the colour between tracks (e.g. a theme without "Grey 2")
            problem("could not take the grid line colour, the divider uses the track gap colour", t);
        }
        withLine.beI((ekS) colour);

        PinDropBox drop = PinDropBox.create(build.firstPinned, build.root, build.panel);
        drop.IvP(withLine);
        drop.sCA(GAP_PX);                                  // a fixed spacer = the gap
        drop.beI((ekS) build.view.mum().zzi());            // "Grey 1": empty track area / gaps between tracks
        AreaHeight hint = new AreaHeight(area, build.pinnedContent);
        drop.Gef(hint);                                    // height: natural until dragged, see AreaHeight

        dYU resizer = dYU.beI(dZS.sCA);                    // BOTTOM edge
        resizer.iMb(false);                                // no horizontal resizing
        resizer.beI(HANDLE_PX);                            // handle = the whole line + gap
        resizer.BCC(false);                                // vertical resizing off = natural height ...
        resizer.GwM(true);                                 // ... until the user drags the edge
        resizer.Hqm(false);                                // natural height while resizing is off
        resizer.beI(new HeightDrag(area));
        resizer.beI((dAc) drop);
        area.add(resizer);                                 // applies a height the user set before (this project)
        if (build.view instanceof aGm) {
            area.pinnedResizer = new WeakReference<>(resizer);
        }
        area.addDrop(drop, hint);
        info.area = area;

        doI.beI(resizer.Afd(), info.anyShown);             // visible only while a pinned row is shown
        String column = columnName(build.view);
        logOnce("area-" + column, "pinned area built in column " + column
                + ": resizable (handle " + (long) HANDLE_PX + " px), own scroll view"
                + (ownBar ? ", scroll bar place taken from here" : "") + ", room below the rows");
        return resizer;
    }

    /** A readable name for the log (no reflection: BML rewrites Class.getSimpleName()). */
    static String columnName(aGj view) {
        if (view instanceof aGq) {
            return "track headers";
        }
        if (view instanceof aGm) {
            return "timeline";
        }
        if (view instanceof aGa) {
            return "launcher slots";
        }
        return view instanceof aGf ? "launcher controls" : "other";
    }

    /** A vertical scroll bar exactly as aZJ builds the arranger's: dUo.beI(vertical), Bqk(true), model, JDx.Gef. */
    static dUo scrollBar(dVI model) {
        dUo bar = dUo.beI(mLC.Gef);
        bar.Bqk(true);
        bar.beI(model);
        bar.beI(JDx.Gef);
        return bar;
    }

    private static final Set<String> LOGGED = Collections.synchronizedSet(new java.util.HashSet<>());

    /** One short line in Bitwig's log per key and session (for the user's test). */
    static void logOnce(String key, String line) {
        try {
            if (LOGGED.add(key)) {
                MOD.log(line);
            }
        } catch (Throwable ignored) {
            // logging must never break anything
        }
    }

    // ---- pinned area per arranger panel: scroll model, the four resizers, the height ----------------

    /** The pinned areas of one arranger panel (its four columns). */
    static final class Area {
        final uVN root;
        final dUD model;
        // the widgets the scroll bars' places are taken from (timeline column) and the bar layer (see columnsWithBar)
        volatile WeakReference<dwF> pinnedScroll = new WeakReference<>(null);
        volatile WeakReference<dwF> lowerScroll = new WeakReference<>(null);
        volatile WeakReference<dYU> pinnedResizer = new WeakReference<>(null);
        volatile WeakReference<BarLayer> barLayer = new WeakReference<>(null);

        /** Lays the scroll bars out again a few frames from now (Bitwig lays out the change first). */
        void scheduleBars() {
            if (barLayer.get() == null) {
                return;
            }
            BarUpdate job = new BarUpdate(this, 3);
            job.clock = dsB.Gef(job);
        }

        private final List<WeakReference<dYU>> resizers = new ArrayList<>();

        Area(aZJ panel, uVN root) {
            this.root = root;
            this.model = dUD.beI(panel); // a scroll model like the panel's own vertical one (aZJ: dUD.beI(this))
        }

        private final List<WeakReference<dwF>> drops = new ArrayList<>();
        private final List<AreaHeight> hints = new ArrayList<>();

        synchronized void addDrop(dwF drop, AreaHeight hint) {
            drops.add(new WeakReference<>(drop));
            hints.add(hint);
        }

        /**
         * Gives every column's drop box a fresh height hint: a new hint object makes dwF.Gef(HLP) lay the box out
         * again (it compares and then invalidates). Used when pinned rows come or go (natural height) and before a
         * dragged height is set (so the hint's max is already "unlimited").
         */
        synchronized void relayoutAll() {
            try {
                scheduleBars();
            } catch (Throwable t) {
                problem("could not schedule the scroll bar update", t);
            }
            for (int i = drops.size() - 1; i >= 0; i--) {
                dwF w = drops.get(i).get();
                if (w == null) {
                    drops.remove(i);
                    hints.remove(i);
                } else {
                    AreaHeight fresh = hints.get(i).copy();
                    hints.set(i, fresh);
                    w.Gef(fresh);
                }
            }
        }

        synchronized void add(dYU resizer) {
            resizers.removeIf(r -> r.get() == null);
            resizers.add(new WeakReference<>(resizer));
            Long height = HEIGHTS.get(root);
            if (height != null) {
                resizer.BCC(true);
                resizer.BBg(height.longValue()); // unboxed! BBg(Long) would pick dYU.BBg(Object) (an unrelated method)
            }
        }

        boolean isUserSized() {
            return HEIGHTS.containsKey(root);
        }

        /** The user dragged one column's edge: every column gets the height; kept for this project. */
        synchronized void setHeight(long height) {
            HEIGHTS.put(root, height);
            relayoutAll(); // the hints' max is "unlimited" from now on
            for (WeakReference<dYU> ref : resizers) {
                dYU r = ref.get();
                if (r != null) {
                    r.BCC(true);
                    r.BBg(height);
                }
            }
        }
    }

    private static final Map<aZJ, Area> AREAS = Collections.synchronizedMap(new WeakHashMap<>());
    /**
     * The height the user dragged, per project (its top-level group), while Bitwig runs. Survives rebuilding
     * the arranger (e.g. switching display profiles); after a restart the area starts at its natural height.
     */
    private static final Map<uVN, Long> HEIGHTS = Collections.synchronizedMap(new WeakHashMap<>());

    static Area areaOf(aZJ panel, uVN root) {
        synchronized (AREAS) {
            Area area = AREAS.get(panel);
            if (area == null || area.root != root) {
                area = new Area(panel, root);
                AREAS.put(panel, area);
            }
            return area;
        }
    }

    /**
     * Height hint of the drop box (the dYU's content). Checked with Bitwig's classes: without it, the area at its
     * natural height would be as stretchable as the scrolling list and get half of the arranger's height.
     * min = MIN_AREA_PX (the edge can be dragged smaller, the rows then scroll), preferred = the pinned rows +
     * line + gap, max = preferred until the user dragged the edge (so the area doesn't grow on its own), then
     * unlimited (so a dragged area can be taller than its rows: empty space). The dYU clamps a dragged height
     * to [min, max] of its content.
     */
    static final class AreaHeight implements HLP {
        private final Area area;
        private final WeakReference<dwF> rows;

        AreaHeight(Area area, dwF rows) {
            this.area = area;
            this.rows = new WeakReference<>(rows);
        }

        AreaHeight copy() {
            return new AreaHeight(area, rows.get());
        }

        private long natural() {
            dwF r = rows.get();
            long h = r == null ? 0L : r.iMb(mLC.Gef); // preferred height of the pinned rows
            return Math.max(MIN_AREA_PX, h + DIVIDER_PX + GAP_PX);
        }

        @Override
        public long Gef(wQ1 sizes) { // min
            return MIN_AREA_PX;
        }

        @Override
        public long beI(wQ1 sizes) { // preferred
            return natural();
        }

        @Override
        public long sCA(wQ1 sizes) { // max
            return area.isUserSized() ? (1L << 40) : natural();
        }
    }

    /** What the pinned area's dYU calls while the user drags its lower edge. */
    static final class HeightDrag implements dYW {
        private final WeakReference<Area> area;

        HeightDrag(Area area) {
            this.area = new WeakReference<>(area);
        }

        @Override
        public void beI(long size, dZS edge, dLi drag) {
            try {
                Area a = area.get();
                if (a != null) {
                    long h = PinRule.clampHeight(size, MIN_AREA_PX);
                    a.setHeight(h);
                    logOnce("drag", "pinned area resized by dragging its edge (first: " + h + " px)");
                }
            } catch (Throwable t) {
                problem("could not resize the pinned area", t);
            }
        }

        @Override
        public void beI(long size, dYP edge, dLi drag) {
            // horizontal resizing is off
        }
    }

    // ---- dropping into the pinned area's empty space ----------------------------------------------

    /**
     * The box around the pinned list, the line and the gap. Bitwig's drag session asks the widget under the
     * mouse (or its nearest parent that accepts drops, dKm) where a drop would go. Over the pinned area's
     * empty space, the line and the gap that is this box: the answer is "right after the last pinned track",
     * as a normal track insertion point of the pinned list (Bitwig moves the tracks itself). After the drop the
     * dropped tracks get pinned (pinAfterDrop). Any failure: no drop here (null), never a crash.
     */
    static final class PinDropBox extends dXL implements dKm {
        private WeakReference<bCf> list = new WeakReference<>(null);
        private WeakReference<aZJ> panel = new WeakReference<>(null);
        private uVN root;

        static PinDropBox create(bCf list, uVN root, aZJ panel) {
            PinDropBox box = new PinDropBox();
            box.list = new WeakReference<>(list);
            box.panel = new WeakReference<>(panel);
            box.root = root;
            box.init();
            return box;
        }

        private void init() {
            MgQ(mLC.Gef); // top to bottom, as dXL.sSO()
            H_();
        }

        aZJ panel() {
            return panel.get();
        }

        @Override
        public OUi beI(aaq dragged, dKT position) {
            try {
                bCf l = list.get();
                if (l == null || root == null) {
                    return null;
                }
                return l.beI(position.wLf(), position.dvk(), UXW.beI, indexAfterLastPinned(root), position);
            } catch (Throwable t) {
                problem("could not compute a drop into the pinned area, the drop is ignored", t);
                return null;
            }
        }
    }

    /** Index in the top level's track list right after the last pinned track (0 if none). */
    static int indexAfterLastPinned(uVN root) {
        List<String> comments = new ArrayList<>();
        for (Object track : root.xDy()) { // xDy: the top level's tracks, top to bottom
            comments.add(track instanceof sJU t ? t.wze() : null); // wze: comment
        }
        return PinRule.indexAfterLastPinned(comments);
    }

    /**
     * The colour of the timeline's bar lines as they look on the track lanes, opaque.
     * Bitwig paints the grid with ju1.beI(boolean, boolean) (bar lines at full strength, bqT), a black (or,
     * with the "light grid" setting, white) line whose alpha comes from the grid contrast setting, over the
     * lanes' background, theme colour "Grey 2" (timeline theme nEh, jTT). Mixed here the same way.
     * Taken when the arranger view is built: changing the grid setting or the theme shows after a rebuild.
     */
    static egG dividerColour(dwF owner) {
        SZB lane = owner.mum().beI("Grey 2").PJ3();        // the lanes' background (a theme colour's value)
        SZB line = ju1.beI(false, true);                   // bar line colour incl. its alpha
        float[] rgba = DividerColour.over(
                new float[] {lane.MgQ(), lane.BBg(), lane.unz(), lane.Anf()},   // r, g, b, alpha
                new float[] {line.MgQ(), line.BBg(), line.unz(), line.Anf()});
        SZB mixed = new SZB(rgba[0], rgba[1], rgba[2], rgba[3]);
        return egG.beI("pinned-tracks divider", mixed);    // a fixed colour, like Bitwig's own theme colours
    }

    // ---- 2. the pinned list: no effect tracks, no master, no "add track" area ------------------

    // bCf.Gef(uVN, aZD) builds a list; HOV() decides about the effect track section and the master row.
    @Hook(id = "pinned-list-without-effects", target = bCf.class,
            method = "Gef(Lcom/bitwig/flt/document/core/iface/uVN;LaZD;)V",
            at = At.REPLACE_CALL, callOwner = bCf.class, call = "HOV()Z", occurrence = 1)
    public static boolean effectsAndMaster(bCf list) {
        try {
            ListInfo info = infoOf(list);
            if (info != null && info.role == Role.PINNED) {
                return false;
            }
        } catch (Throwable t) {
            problem("could not check a track list", t);
        }
        return list.HOV(); // what Bitwig does
    }

    @Hook(id = "pinned-list-add-area", target = bCf.class,
            method = "Gef(Lcom/bitwig/flt/document/core/iface/uVN;LaZD;)V",
            at = At.REPLACE_CALL, callOwner = bCf.class, call = "nf_()LbBY;", occurrence = 1)
    public static bBY addTrackArea(bCf list) {
        bBY area = list.nf_(); // what Bitwig does
        try {
            ListInfo info = infoOf(list);
            if (info != null && info.role == Role.PINNED && area != null) {
                HIDDEN_ADD_AREAS.add(area);
                area.t_(false);
            }
        } catch (Throwable t) {
            problem("could not check a track list", t);
        }
        return area;
    }

    // bCf.fBD() shows/hides the "add track" area whenever the list changes.
    @Hook(id = "pinned-list-add-area-hidden", target = bCf.class, method = "fBD()V",
            at = At.REPLACE_CALL, callOwner = bBY.class, call = "t_(Z)V", occurrence = 1)
    public static void showAddTrackArea(bBY area, boolean show) {
        area.t_(show && !HIDDEN_ADD_AREAS.contains(area));
    }

    // ---- 3. the rows: pinned list shows only pinned tracks, the scrolling list all others ------

    /** The row just built by bCh.beI(zCn), waiting for its visibility binding a few instructions later. */
    private record Pending(ListInfo info, zCn track, dwF row) {
    }

    private static final ThreadLocal<Pending> PENDING = new ThreadLocal<>();

    @Hook(id = "row-of-track", target = bCh.class,
            method = "beI(Lcom/bitwig/flt/document/core/iface/zCn;)LdwF;",
            at = At.REPLACE_CALL, callOwner = bCf.class, call = "unz(LYCD;)LdwF;", occurrence = 1)
    public static dwF trackRow(bCf list, YCD track) {
        dwF row = list.unz(track); // what Bitwig does (may build nested lists; PENDING is set afterwards)
        notePending(list, track, row);
        return row;
    }

    @Hook(id = "row-of-group", target = bCh.class,
            method = "beI(Lcom/bitwig/flt/document/core/iface/zCn;)LdwF;",
            at = At.REPLACE_CALL, callOwner = bCf.class, call = "Gef(Lcom/bitwig/flt/document/core/iface/uVN;)LdwF;", occurrence = 1)
    public static dwF groupRow(bCf list, uVN group) {
        dwF row = list.Gef(group); // what Bitwig does
        notePending(list, group, row);
        return row;
    }

    private static void notePending(bCf list, zCn track, dwF row) {
        PENDING.remove();
        try {
            ListInfo info = infoOf(list);
            if (info != null && row != null) {
                PENDING.set(new Pending(info, track, row));
            }
        } catch (Throwable t) {
            problem("could not check a track list", t);
        }
    }

    // bCh.beI(zCn): doI.beI(row.Afd(), new m32(track.Ml2(), showDeactivated)) binds the row's visibility.
    @Hook(id = "row-visibility", target = bCh.class,
            method = "beI(Lcom/bitwig/flt/document/core/iface/zCn;)LdwF;",
            at = At.REPLACE_CALL, callOwner = doI.class, call = "beI(Lcom/bitwig/ramona/core/EO;LuB1;)V", occurrence = 1)
    public static void bindRowVisibility(EO visible, uB1 bitwigRule) {
        Pending pending = PENDING.get();
        PENDING.remove();
        uB1 rule = bitwigRule;
        if (pending != null) {
            try {
                rule = withPinCondition(pending, bitwigRule);
            } catch (Throwable t) {
                rule = bitwigRule;
                problem("could not filter a track row, it is shown as usual", t);
            }
        }
        doI.beI(visible, rule); // what Bitwig does, with our rule
    }

    private static uB1 withPinCondition(Pending pending, uB1 bitwigRule) {
        if (!(pending.track() instanceof sJU track)) {
            return bitwigRule;
        }
        // Live "comment contains #pin": KNG maps the comment value and passes on its change events.
        Function<Object, Object> pinned = comment -> PinRule.isPinned(comment instanceof String s ? s : null);
        KNG isPinned = new KNG(track.GKF(), pinned); // GKF: the track's comment as a value
        if (pending.info().role == Role.MAIN) {
            uB1 notPinned = new m32(new sFY(isPinned), pending.info().showAll); // NOT pinned (or pinned area missing)
            ROW_CONDITIONS.put(pending.row(), notPinned);
            return new ccS(bitwigRule, notPinned);          // shown AND NOT pinned
        }
        ROW_CONDITIONS.put(pending.row(), isPinned);
        uB1 rule = new ccS(bitwigRule, isPinned);           // shown AND pinned
        synchronized (pending.info()) {
            pending.info().rows.put(pending.row(), rule);
            // The pinned area is shown while any row is. Careful: the argument must be typed uB1. For an lIU
            // argument Java picks lIU.beI(lIU) (builds a NEW combined value, adds nothing), found by the probe.
            pending.info().anyShown.beI(rule);
        }
        ListInfo info = pending.info();
        rule.addListener(new NVD() { // a pinned row shown/hidden: the area's natural height changed
            @Override
            public void eventOccurred(Object event) {
                try {
                    Area a = info.area;
                    if (a != null) {
                        a.relayoutAll();
                    }
                } catch (Throwable t) {
                    problem("could not lay out the pinned area again", t);
                }
            }
        });
        return rule;
    }

    /** Our extra condition per filtered row ("pinned" or "not pinned"), for Bitwig's direct visibility calls. */
    private static final Map<dwF, uB1> ROW_CONDITIONS = Collections.synchronizedMap(new WeakHashMap<>());

    // Besides the binding, bCf.fBD() also sets every row's visibility directly (show deactivated tracks,
    // focus mode) whenever the list or those settings change. Without this hook it would show the hidden
    // copies again (each track twice). A row it shows only stays shown if our condition says so too.
    @Hook(id = "row-visibility-refresh", target = bCf.class, method = "fBD()V",
            at = At.REPLACE_CALL, callOwner = dwF.class, call = "t_(Z)V", occurrence = 1)
    public static void setRowVisible(dwF row, boolean visible) {
        boolean shown = visible;
        if (shown) {
            try {
                uB1 condition = ROW_CONDITIONS.get(row);
                if (condition != null) {
                    shown = Boolean.TRUE.equals(condition.getValue());
                }
            } catch (Throwable t) {
                shown = visible;
                problem("could not check a track row's pin", t);
            }
        }
        row.t_(shown); // what Bitwig does, with our condition
    }

    // bCh.Gef(dwF, zCn, int) removes a row (track deleted or moved into a group): take it out of anyShown.
    @Hook(id = "row-removed", target = bCh.class,
            method = "Gef(LdwF;Lcom/bitwig/flt/document/core/iface/zCn;I)V",
            at = At.REPLACE_CALL, callOwner = bCf.class, call = "MgQ(LdwF;Lcom/bitwig/flt/document/core/iface/zCn;)V", occurrence = 1)
    public static void rowRemoved(bCf list, dwF row, zCn track) {
        try {
            ListInfo info = LISTS.get(list);
            if (info != null && info.role == Role.PINNED) {
                synchronized (info) {
                    uB1 rule = info.rows.remove(row);
                    if (rule != null) {
                        info.anyShown.Gef(rule);
                    }
                }
            }
        } catch (Throwable t) {
            problem("could not forget a removed row", t);
        }
        list.MgQ(row, track); // what Bitwig does
    }

    // ---- 3b. drag & drop in the pinned area --------------------------------------------------------
    // 0.1.0-dev.2 crashed Bitwig when a track was dragged over the pinned area (NullPointerException in
    // epr.Gef via bCf.beI(dKT), line 637): with effect tracks in the project, bCf's drop position code reads the
    // effect track box (field Anf) without a null check, behind "uVN.IDq() > 0" (number of effect tracks).
    // The pinned lists have no effect box (HOV() = false). Every read of Anf outside the builder sits behind such
    // an IDq() check, in exactly these two methods; for pinned lists they now see 0 effect tracks, like a
    // project without any (the pinned lists don't show effect tracks).
    private static final ThreadLocal<Boolean> DROP_IN_PINNED = new ThreadLocal<>();

    @Hook(id = "drop-position-list", target = bCf.class,
            method = "beI(LdKT;)Lcom/bitwig/flt/document/core/iface/clipboard/track/TrackInsertionPoint;", at = At.ENTRY)
    public static void dropPositionStart(@This bCf list) {
        DROP_IN_PINNED.set(isPinnedList(list));
    }

    @Hook(id = "drop-position-list-inner", target = bCf.class,
            method = "beI(DDLdKT;)Lcom/bitwig/flt/document/core/iface/clipboard/track/TrackInsertionPoint;", at = At.ENTRY)
    public static void dropPositionInnerStart(@This bCf list) {
        DROP_IN_PINNED.set(isPinnedList(list));
    }

    /** The number of effect tracks as the drop position code sees it: 0 in a pinned list. */
    private static int effectTrackCount(uVN group) {
        return Boolean.TRUE.equals(DROP_IN_PINNED.get()) ? 0 : group.IDq(); // IDq: number of effect tracks
    }

    /** The "end of the list" index the drop position code uses: right after the last pinned track in a pinned list. */
    private static int trackCount(uVN group) {
        if (Boolean.TRUE.equals(DROP_IN_PINNED.get())) {
            try {
                return indexAfterLastPinned(group);
            } catch (Throwable t) {
                problem("could not find the last pinned track", t);
            }
        }
        return group.qaW(); // what Bitwig does
    }

    @Hook(id = "drop-end-after-pinned", target = bCf.class,
            method = "beI(LdKT;)Lcom/bitwig/flt/document/core/iface/clipboard/track/TrackInsertionPoint;",
            at = At.REPLACE_CALL, callOwner = uVN.class, call = "qaW()I", occurrence = 1)
    public static int endIndex(uVN group) {
        return trackCount(group);
    }

    @Hook(id = "drop-end-after-pinned-inner", target = bCf.class,
            method = "beI(DDLdKT;)Lcom/bitwig/flt/document/core/iface/clipboard/track/TrackInsertionPoint;",
            at = At.REPLACE_CALL, callOwner = uVN.class, call = "qaW()I", occurrence = 1)
    public static int endIndexInner(uVN group) {
        return trackCount(group);
    }

    @Hook(id = "drop-no-effects-1", target = bCf.class,
            method = "beI(LdKT;)Lcom/bitwig/flt/document/core/iface/clipboard/track/TrackInsertionPoint;",
            at = At.REPLACE_CALL, callOwner = uVN.class, call = "IDq()I", occurrence = 1)
    public static int effectTracks1(uVN group) {
        return effectTrackCount(group);
    }

    @Hook(id = "drop-no-effects-2", target = bCf.class,
            method = "beI(LdKT;)Lcom/bitwig/flt/document/core/iface/clipboard/track/TrackInsertionPoint;",
            at = At.REPLACE_CALL, callOwner = uVN.class, call = "IDq()I", occurrence = 2)
    public static int effectTracks2(uVN group) {
        return effectTrackCount(group);
    }

    @Hook(id = "drop-no-effects-3", target = bCf.class,
            method = "beI(LdKT;)Lcom/bitwig/flt/document/core/iface/clipboard/track/TrackInsertionPoint;",
            at = At.REPLACE_CALL, callOwner = uVN.class, call = "IDq()I", occurrence = 3)
    public static int effectTracks3(uVN group) {
        return effectTrackCount(group);
    }

    @Hook(id = "drop-no-effects-inner", target = bCf.class,
            method = "beI(DDLdKT;)Lcom/bitwig/flt/document/core/iface/clipboard/track/TrackInsertionPoint;",
            at = At.REPLACE_CALL, callOwner = uVN.class, call = "IDq()I", occurrence = 1)
    public static int effectTracksInner(uVN group) {
        return effectTrackCount(group);
    }

    // Safety net: Bitwig's drag & drop session (dKk) asks the list under the mouse where a drop would go and
    // tells it about feedback and the drop. If a PINNED list fails there anyway, the drop is ignored (null =
    // "no drop here", which dKk handles) and logged, instead of taking Bitwig down. Other lists: unchanged.
    @Hook(id = "drag-safe-query", target = dKk.class, method = "Gef(LdKU;)Z",
            at = At.REPLACE_CALL, callOwner = dKm.class, call = "beI(Laaq;LdKT;)LOUi;", occurrence = 1)
    public static OUi safeDropTarget(dKm target, aaq dragged, dKT position) {
        return dropTarget(target, dragged, position);
    }

    @Hook(id = "drag-safe-query-2", target = dKk.class, method = "beI(LdKT;)V",
            at = At.REPLACE_CALL, callOwner = dKm.class, call = "beI(Laaq;LdKT;)LOUi;", occurrence = 1)
    public static OUi safeDropTarget2(dKm target, aaq dragged, dKT position) {
        return dropTarget(target, dragged, position);
    }

    private static OUi dropTarget(dKm target, aaq dragged, dKT position) {
        OUi result;
        try {
            result = target.beI(dragged, position); // what Bitwig does
        } catch (RuntimeException | LinkageError e) {
            if (!isPinnedList(target)) {
                throw e; // not ours: Bitwig's own behaviour
            }
            problem("drag & drop over the pinned tracks failed, the drop is ignored", e);
            result = null;
        }
        try {
            Role area = areaOf(target);
            lastQueryArea = area;
            lastQueryPinned = area == Role.PINNED;
            List<sJU> tracks = result == null ? List.of() : draggedTracks(dragged);
            lastQuery = new Query(new WeakReference<>(target), area, tracks);
            if (lastQueryPinned) {
                logDrag("drag over the pinned area: " + describe(target) + " -> " + describe(result) + ", tracks dragged: " + tracks.size());
            }
        } catch (Throwable t) {
            lastQuery = null;
            problem("could not check where tracks are dragged to", t);
        }
        return result;
    }

    /** True while the drag session's latest question went to the pinned area (for the insertion line). */
    private static volatile boolean lastQueryPinned = false;
    /** The area of the drag session's latest question (PINNED, MAIN or null = elsewhere). */
    private static volatile Role lastQueryArea = null;

    /** The drag session's latest question: its target, that target's area and the dragged tracks (empty: no track drag). */
    private record Query(WeakReference<Object> target, Role area, List<sJU> tracks) {
    }

    private static volatile Query lastQuery = null;

    /**
     * The area a drop target belongs to: the pinned area's drop box -> PINNED; a track list -> the role of the nearest
     * top-level list it is (or sits in: a group's list inside a top-level list); anything else -> null.
     */
    static Role areaOf(Object target) {
        if (target instanceof PinDropBox) {
            return Role.PINNED;
        }
        if (!(target instanceof dwF widget)) {
            return null;
        }
        for (dwF w = widget; w != null; w = w.oRH()) { // oRH: parent
            if (w instanceof bCf list) {
                ListInfo info = LISTS.get(list);
                if (info != null) {
                    return info.role;
                }
            }
        }
        return null;
    }

    /**
     * The tracks being dragged: track drags carry Bitwig's track clipboard data (PPR, jTs() = the tracks, which is what
     * Bitwig moves). Clips, devices, files etc. are not PPR -> empty list: such drops never pin or unpin.
     */
    static List<sJU> draggedTracks(aaq dragged) {
        if (dragged == null || !dragged.Gef(PPR.class)) { // aaq.Gef(Class): the data is (or holds) that kind
            return List.of();
        }
        Object data = dragged instanceof PPR ? dragged : dragged.sCA(PPR.class); // aaq.sCA(Class): that part of the data
        if (!(data instanceof PPR tracksData)) {
            return List.of();
        }
        List<sJU> tracks = new ArrayList<>();
        for (Object track : tracksData.jTs()) {
            if (track instanceof sJU t) {
                tracks.add(t);
            }
        }
        return tracks;
    }
    private static int dragLogs = 0;
    private static String lastDragLog = "";

    /** Lines about drags over the pinned area, only when they change, up to 60 per session (for the user's test). */
    static void logDrag(String line) {
        try {
            if (!line.equals(lastDragLog) && dragLogs < 60) {
                lastDragLog = line;
                dragLogs++;
                MOD.log(line);
            }
        } catch (Throwable ignored) {
            // logging must never break anything
        }
    }

    static String describe(Object o) {
        try {
            if (o == null) {
                return "no drop here";
            }
            if (o instanceof PinDropBox) {
                return "empty space of the pinned area";
            }
            if (o instanceof bCf l) {
                ListInfo info = LISTS.get(l);
                return (info == null ? "a track list" : info.role == Role.PINNED ? "pinned list" : "lower list");
            }
            if (o instanceof TrackInsertionPoint tip) {
                return "insert at index " + tip.ZRB() + " (" + tip.jTs() + ")"; // ZRB: index, jTs: section
            }
            return "other";
        } catch (Throwable t) {
            return "?";
        }
    }


    @Hook(id = "drag-safe-feedback", target = dKk.class, method = "beI(LdKT;)V",
            at = At.REPLACE_CALL, callOwner = dKm.class, call = "beI(Lila;LOUi;)V", occurrence = 1)
    public static void safeFeedback(dKm target, ila feedback, OUi where) {
        feedback(target, feedback, where);
    }

    @Hook(id = "drag-safe-feedback-end", target = dKk.class, method = "sCA()V",
            at = At.REPLACE_CALL, callOwner = dKm.class, call = "beI(Lila;LOUi;)V", occurrence = 1)
    public static void safeFeedbackEnd(dKm target, ila feedback, OUi where) {
        feedback(target, feedback, where);
    }

    private static void feedback(dKm target, ila feedback, OUi where) {
        try {
            target.beI(feedback, where); // what Bitwig does
        } catch (RuntimeException | LinkageError e) {
            if (!isPinnedList(target)) {
                throw e;
            }
            problem("drag & drop feedback over the pinned tracks failed, ignored", e);
        }
    }

    @Hook(id = "drag-safe-drop", target = dKk.class, method = "beI(LdKY;)Lcom/bitwig/windowing_system/odK;",
            at = At.REPLACE_CALL, callOwner = dKm.class, call = "beI(Lila;LdKY;)V", occurrence = 1)
    public static void safeDrop(dKm target, ila feedback, dKY drop) {
        try {
            target.beI(feedback, drop); // what Bitwig does (dKk has just done the drop itself)
        } catch (RuntimeException | LinkageError e) {
            if (!isPinnedList(target)) {
                throw e;
            }
            problem("dropping onto the pinned tracks failed, the drop is ignored", e);
        }
        if (isPinnedList(target)) {
            logDrag("dropped on the pinned area: " + describe(target));
        }
        try {
            Query q = lastQuery;
            // feedback (ila) is set exactly when dKk.beI(dKY) has carried the drop out (null: rejected, nothing moved)
            if (feedback != null && q != null && q.target().get() == target && !q.tracks().isEmpty() && q.area() != null) {
                lastQuery = null;
                tagAfterDrop(q.tracks(), q.area() == Role.PINNED);
            }
        } catch (Throwable t) {
            problem("could not pin/unpin the dropped tracks", t);
        }
    }

    /**
     * After a drop of tracks (on the next frame, when Bitwig's move is done): dropped onto the pinned area -> pin them,
     * dropped onto the lower area -> unpin them. One undo step each ("Pin to Top" / "Unpin"), after Bitwig's move step.
     * Reordering inside the pinned area pins nothing new (already pinned); moves inside the lower area unpin nothing
     * (not pinned). Only the dragged tracks (PPR) are touched.
     */
    static void tagAfterDrop(List<sJU> tracks, boolean pin) {
        TagAfterDrop job = new TagAfterDrop(tracks, pin);
        job.clock = dsB.Gef(job); // run aboutToPaint once, on the next frame
    }

    static final class TagAfterDrop implements doe {
        private final List<WeakReference<sJU>> tracks = new ArrayList<>();
        private final boolean pin;
        volatile dsB clock;

        TagAfterDrop(List<sJU> tracks, boolean pin) {
            for (sJU t : tracks) {
                this.tracks.add(new WeakReference<>(t));
            }
            this.pin = pin;
        }

        @Override
        public void aboutToPaint(dre frame) {
            try {
                if (clock != null) {
                    clock.beI(); // unregister: once is enough
                    clock = null;
                }
            } catch (Throwable t) {
                problem("could not stop the frame callback", t);
            }
            try {
                List<sJU> list = new ArrayList<>();
                for (WeakReference<sJU> r : tracks) {
                    sJU t = r.get();
                    if (t != null) {
                        list.add(t);
                    }
                }
                int n = pin ? PinnedTracksActions.pinTracks(list) : PinnedTracksActions.unpinTracks(list);
                if (n > 0) {
                    logDrag((pin ? "pinned " : "unpinned ") + n + " of " + list.size() + " dropped track(s) (dropped on the "
                            + (pin ? "pinned" : "lower") + " area)");
                }
            } catch (Throwable t) {
                problem("could not pin/unpin the dropped tracks", t);
            }
        }
    }


    // ---- 3c. the orange insertion line while dragging tracks ------------------------------------
    // The panel computes the line in aZJ.MgQ(TrackInsertionPoint): list = aZJ.MgQ(group) (for the top level the
    // scrolling list), row = list.beI(track) (bCf.beI(zCn)), line at the row's top ("before") or bottom ("after"),
    // across all columns. A pinned track's row in the scrolling list is hidden (0 px), so the line went to a hidden
    // place. Now a hidden row is replaced by the shown row of the same track in the panel's other top-level list.
    // And over the pinned area, "before an unpinned track" (e.g. the drop into the empty space: right after the last
    // pinned track) is drawn as "after the track before it" (aZD.sCA), i.e. under the last pinned track.

    @Hook(id = "insert-line-row-1", target = aZJ.class,
            method = "MgQ(Lcom/bitwig/flt/document/core/iface/clipboard/track/TrackInsertionPoint;)Lcom/bitwig/base/geom/uXa;",
            at = At.REPLACE_CALL, callOwner = buZ.class, call = "beI(Lcom/bitwig/flt/document/core/iface/zCn;)LdwF;", occurrence = 1)
    public static dwF insertLineRow1(buZ list, zCn track) {
        return shownRow(list, track);
    }

    @Hook(id = "insert-line-row-2", target = aZJ.class,
            method = "MgQ(Lcom/bitwig/flt/document/core/iface/clipboard/track/TrackInsertionPoint;)Lcom/bitwig/base/geom/uXa;",
            at = At.REPLACE_CALL, callOwner = buZ.class, call = "beI(Lcom/bitwig/flt/document/core/iface/zCn;)LdwF;", occurrence = 2)
    public static dwF insertLineRow2(buZ list, zCn track) {
        return shownRow(list, track);
    }

    @Hook(id = "insert-line-row-3", target = aZJ.class,
            method = "MgQ(Lcom/bitwig/flt/document/core/iface/clipboard/track/TrackInsertionPoint;)Lcom/bitwig/base/geom/uXa;",
            at = At.REPLACE_CALL, callOwner = buZ.class, call = "beI(Lcom/bitwig/flt/document/core/iface/zCn;)LdwF;", occurrence = 3)
    public static dwF insertLineRow3(buZ list, zCn track) {
        return shownRow(list, track);
    }

    /** The track's row in this list if shown, else its shown row in the panel's other top-level list. */
    static dwF shownRow(buZ list, zCn track) {
        dwF row = list.beI(track); // what Bitwig does (bCf.beI(zCn))
        try {
            if (row != null && shownUpwards(row)) {
                return row;
            }
            aZJ panel = list.XzC(); // the list's panel
            synchronized (LISTS) {
                for (Map.Entry<bCf, ListInfo> e : LISTS.entrySet()) {
                    if (e.getKey() != list && e.getKey() instanceof buZ other && other.XzC() == panel) {
                        dwF r = other.beI(track);
                        if (r != null && shownUpwards(r)) {
                            return r;
                        }
                    }
                }
            }
        } catch (Throwable t) {
            problem("could not find a shown row for the insertion line", t);
        }
        return row;
    }

    /** True if the widget and all its parents are visible. */
    static boolean shownUpwards(dwF widget) {
        for (dwF w = widget; w != null; w = w.oRH()) {
            if (!w.KrW()) {
                return false;
            }
        }
        return true;
    }

    // aZD.beI(ijY, OUi) paints the line: rect = beI(OUi) (= aZJ.MgQ(TIP)), clip = XzC(), then draws. aZJ.XzC() is the
    // header column's SCROLLING view (aGq.rcd()) in panel coordinates: everything above it, i.e. the whole pinned area,
    // was cut off (proven in bytecode; dev.4 fixed the line's position but not this). The clip is extended upwards to the
    // top of the pinned scroll view while the pinned area is shown.
    @Hook(id = "insert-line-clip", target = aZD.class, method = "beI(Lcom/bitwig/graphics/ijY;LOUi;)V",
            at = At.REPLACE_CALL, callOwner = aZD.class, call = "XzC()Lcom/bitwig/base/geom/uXa;", occurrence = 1)
    public static uXa insertLineClip(aZD panel) {
        uXa clip = panel.XzC(); // what Bitwig does
        try {
            if (clip != null && panel instanceof aZJ p) {
                Area a = AREAS.get(p);
                dYU resizer = a == null ? null : a.pinnedResizer.get();
                dwF pinned = a == null ? null : a.pinnedScroll.get();
                if (resizer != null && pinned != null && resizer.KrW()) { // pinned area shown
                    IqI top = epr.beI(pinned, new IqI(), p); // the pinned scroll view's top-left in panel coordinates
                    long y = top.Anf();
                    if (y >= 0 && y < clip.BBg()) {
                        uXa wider = new uXa(clip.MgQ(), y, clip.unz(), clip.BBg() + clip.Anf() - y);
                        logDrag("insertion line clip extended to the pinned area: y " + clip.BBg() + " -> " + y);
                        return wider;
                    }
                }
            }
        } catch (Throwable t) {
            problem("could not extend the insertion line's clip to the pinned area", t);
        }
        return clip;
    }

    @Hook(id = "insert-line-rect", target = aZD.class, method = "beI(Lcom/bitwig/graphics/ijY;LOUi;)V",
            at = At.REPLACE_CALL, callOwner = aZD.class, call = "beI(LOUi;)Lcom/bitwig/base/geom/uXa;", occurrence = 1)
    public static uXa insertLineRect(aZD panel, OUi where) {
        uXa rect = panel.beI(where); // what Bitwig does (aZJ.MgQ(TIP))
        try {
            if (rect != null && lastQueryPinned) {
                logDrag("insertion line drawn at x=" + rect.MgQ() + " y=" + rect.BBg() + " w=" + rect.unz() + " h=" + rect.Anf()
                        + " for " + describe(where));
            }
        } catch (Throwable ignored) {
            // logging only
        }
        return rect;
    }

    /** Whether a track's row is shown in that area: top-level tracks by their pin, others (inside groups) everywhere. */
    static boolean shownIn(zCn track, Role area) {
        if (!(track instanceof sJU t)) {
            return true;
        }
        if (t.QJW() == null || t.QJW() != t.TUb()) { // QJW: parent group, TUb: top level
            return true;
        }
        return PinRule.isPinned(t.wze()) == (area == Role.PINNED);
    }

    @Hook(id = "insert-line-after-pinned", target = aZJ.class,
            method = "MgQ(Lcom/bitwig/flt/document/core/iface/clipboard/track/TrackInsertionPoint;)Lcom/bitwig/base/geom/uXa;",
            at = At.REPLACE_CALL, callOwner = aZJ.class,
            call = "beI(Lcom/bitwig/flt/document/core/iface/clipboard/track/TrackInsertionPoint;)Z", occurrence = 1)
    public static boolean insertLineBefore(aZJ panel, TrackInsertionPoint where) {
        boolean before = panel.beI(where); // what Bitwig does: draw the line at the top of the track after it
        try {
            Role area = lastQueryArea;
            if (area != null) {
                zCn next = panel.Gef(where); // the track after the insertion point (line at its top)
                zCn previous = panel.sCA(where); // the track before it (line at its bottom)
                // The line must sit on a row shown in the area the mouse is over: next/previous may be shown only in the
                // other area (a pinned track between two lower tracks, or the first lower track after the pinned ones).
                if (before && !shownIn(next, area) && previous != null && shownIn(previous, area)) {
                    return false; // -> the bottom of the track before it
                }
                if (!before && previous != null && !shownIn(previous, area) && next != null && shownIn(next, area)) {
                    return true; // -> the top of the track after it
                }
            }
        } catch (Throwable t) {
            problem("could not place the insertion line in the pinned area", t);
        }
        return before;
    }

    // ---- 4. "find the row of this track": prefer a row that is shown ---------------------------

    // aGq.beI(zCn) returns the first bDm in the widget tree whose track matches, shown or not.
    // The pinned list comes first in the tree, so for an unpinned track that would be its hidden copy.
    @Hook(id = "row-lookup-shown", target = aGq.class,
            method = "beI(Lcom/bitwig/flt/document/core/iface/zCn;)LbDm;",
            at = At.REPLACE_CALL, callOwner = epr.class, call = "beI(LdwF;Ltwa;Z)LdwF;", occurrence = 1)
    public static dwF findTrackRow(dwF root, twa test, boolean flag) {
        try {
            dwF shown = epr.beI(root, shownOnly(root, test), flag);
            if (shown != null) {
                return shown;
            }
        } catch (Throwable t) {
            problem("could not look for a shown track row", t);
        }
        return epr.beI(root, test, flag); // Bitwig's search (e.g. rows inside a closed group)
    }

    // aGq.beI(mIM) does the same for automation lanes.
    @Hook(id = "lane-lookup-shown", target = aGq.class, method = "beI(LmIM;)LbBC;",
            at = At.REPLACE_CALL, callOwner = epr.class, call = "beI(LdwF;Ltwa;)LdwF;", occurrence = 1)
    public static dwF findLaneRow(dwF root, twa test) {
        try {
            dwF shown = epr.beI(root, shownOnly(root, test));
            if (shown != null) {
                return shown;
            }
        } catch (Throwable t) {
            problem("could not look for a shown automation lane", t);
        }
        return epr.beI(root, test);
    }

    private static twa shownOnly(dwF root, twa test) {
        return widget -> test.accepts(widget) && isShown(widget, root);
    }

    /** True if the widget and all its parents up to root are visible. */
    static boolean isShown(Object widget, dwF root) {
        for (dwF w = widget instanceof dwF d ? d : null; w != null && w != root; w = w.oRH()) { // oRH: parent
            if (!w.KrW()) { // KrW: visible
                return false;
            }
        }
        return true;
    }

    private static void problem(String what, Throwable t) {
        if (!loggedProblem) {
            loggedProblem = true;
            MOD.log(what, t);
        }
    }
}
