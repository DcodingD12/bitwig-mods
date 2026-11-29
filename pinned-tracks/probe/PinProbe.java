import com.bitwig.base.geom.JDx;
import com.bitwig.base.geom.ijY;
import com.bitwig.base.geom.mLC;
import com.bitwig.base.geom.uXa;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeElement;
import java.lang.classfile.MethodModel;
import java.lang.classfile.instruction.FieldInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.classfile.instruction.TypeCheckInstruction;
import java.nio.file.Files;
import java.nio.file.Path;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.zip.ZipFile;

/**
 * Flow test of pinned-tracks' building blocks with Bitwig's REAL classes (installed bitwig.jar, read only, no UI).
 * Compiled against bitwig.jar (default package, Bitwig 6.1.7 names).
 *
 * 1. Visibility rules as the hook builds them (row: "Bitwig's rule AND pinned" / "... AND NOT pinned",
 *    area: "any pinned row shown"), driven by a stand-in for a track comment: values and change events.
 * 2. The pinned area [[content, line 2 px], gap 20 px] bound to "any pinned row shown": hidden = no space in its
 *    parent, shown = content + line + gap; painted: line right below the content, gap below it, both full width.
 * 3. The divider colour object (egG.beI(name, SZB)) gives back exactly the mixed colour.
 * 4. Every concrete arranger column (subclass of aGj) is one the mod handles (0.1.0-dev.1 missed the timeline
 *    and launcher columns, so the clips of pinned tracks still scrolled).
 * 5. Outside its builder, bCf reads the effect track box (Anf, missing in pinned lists) only in the two drop
 *    methods the mod guards (0.1.0-dev.2 crashed Bitwig there when dragging over the pinned area).
 * 6. The columns build top-level track lists outside kwH() only where the mod handles it (aGa.Gef -> bDO;
 *    0.1.0-dev.2 missed it: empty slot rows of pinned tracks in the lower clip launcher grid).
 * 7. (0.2.0) The resizable pinned area (dYU + the mod's height hint, same calls as the hook) next to a stretchable
 *    scrolling list: natural height = rows + line + gap (the list gets the rest), the edge handle is active, a dragged
 *    height is used (taller = empty space), never below the minimum.
 * 7b. (0.2.0-dev.2) Mouse press on the area: with the handle = line + gap (22 px) a press on the line or the gap starts
 *    the resize drag, a press on the pinned rows doesn't (dev.1 used 5 px: only the gap's bottom 5 px, proven here too).
 *    With the growable spacer below the rows (inside the scroll view), a dragged-taller area grows the scroll part and the
 *    line moves down; the rows stay on top (dev.1: the line stayed under the rows, the room went below the gap).
 * 7c. (0.2.0-dev.3) Scroll bars: the column that replaces the bar in aZJ's overlay dZo [columns, bar]
 *    ([spacer, holder with fixed height + pinned bar, spacer, Bitwig's bar], aligned RIGHT): all values 0 = Bitwig's bar
 *    at full height (its old look); with values both bars get real size at the right place (stand-ins for dUo, which
 *    needs the running app). Also: Bitwig's Dix is only a minimum (its max stays the widget's own), the mod's
 *    FixedHeight-like hint really fixes the height.
 * 7d. (0.2.0-dev.4) The self-placing bar layer (as the hook's BarLayer: a dXL whose layout first runs Bitwig's box
 *    layout and then sets both bars' rectangles itself, like dUr.iK_), inside aZJ's overlay next to the columns:
 *    the bars end up exactly along the pinned and the lower scroll view; without a pinned area Bitwig's bar gets the
 *    full height. Stand-ins for dUo; the layer is a copy of the hook's logic.
 * 8b. (0.2.0-dev.5) The insertion line's clip (aZJ.XzC) is the header column's scrolling view (aGq.rcd), so the pinned
 *    area above it was cut off; aZD.beI(ijY, OUi) calls XzC() and beI(OUi) once each (as hooked); dVg.iK_ writes the
 *    model's visible/content sizes (dUD.beI(JJ)) that the scroll bar's auto-hide reads.
 * 8c. (0.2.0-dev.6) Only Bitwig's track drag data (PPR) pins/unpins after a drop: device/clip data are droppable on
 *    track insertion points (WNY) but are no PPR.
 * 8. (0.2.0) Bytecode facts the hook relies on: only aGq overrides Xit() (true), qaW() appears once in each drop
 *    method, dKm has exactly one abstract method.
 *
 * Run: sh tools/probe-pinned.sh   (prints PIN_PROBE_OK or fails)
 */
public final class PinProbe {
    private static int failures = 0;

    /** Stand-in for a track's comment value (Bitwig's is the document attribute behind sJU.GKF()). */
    static final class Comment extends uLF implements uB1 {
        private Object value;

        Comment(String v) {
            value = v;
        }

        public Object getValue() {
            return value;
        }

        public boolean isSettable() {
            return true;
        }

        public void setValue(Object v) {
            Object old = value;
            value = v;
            fireValueChanged(this, v, old);
        }

        public boolean isObservable() {
            return true;
        }
    }

    /** Counts change events of a value (like a bound widget property would get them). */
    static final class Events implements NVD {
        int count;

        public void eventOccurred(Object e) {
            count++;
        }
    }

    public static void main(String[] args) throws Exception {
        rules();
        layout();
        paintArea();
        resizableArea();
        scrollBarColumn();
        barLayer();
        colour();
        columns(args.length > 0 ? args[0] : null, args.length > 1 ? args[1] : null);
        if (failures > 0) {
            System.out.println("PIN_PROBE_FAILED " + failures);
            System.exit(1);
        }
        System.out.println("PIN_PROBE_OK");
    }

    private static boolean yes(uB1 v) {
        return (Boolean) v.getValue();
    }

    private static void rules() {
        Function<Object, Object> pinned = c -> bitwigmods_PinRule_isPinned(c instanceof String s ? s : null);
        Comment comment = new Comment("lead");
        Comment shownByBitwig = new Comment(null); // Bitwig's rule stand-in: "active OR show deactivated"
        m32 bitwigRule = new m32(new ccS()); // OR of one AND-of-nothing (= yes)
        KNG isPinned = new KNG(comment, pinned);
        ccS mainRow = new ccS(bitwigRule, new sFY(isPinned));
        ccS pinnedRow = new ccS(bitwigRule, isPinned);
        m32 anyShown = new m32();
        Events areaEvents = new Events();
        Events mainEvents = new Events();
        anyShown.addListener(areaEvents);
        mainRow.addListener(mainEvents);

        check("no pinned rows yet: area hidden", !yes(anyShown));
        anyShown.beI((uB1) pinnedRow); // typed uB1: an lIU argument would pick lIU.beI(lIU)
        check("unpinned: main row shown", yes(mainRow));
        check("unpinned: pinned row hidden", !yes(pinnedRow));
        check("unpinned: area hidden", !yes(anyShown));

        comment.setValue("lead #pin");
        check("pinned: main row hidden", !yes(mainRow));
        check("pinned: pinned row shown", yes(pinnedRow));
        check("pinned: area shown", yes(anyShown));
        check("pinned: main row got a change event", mainEvents.count > 0);
        check("pinned: area got a change event", areaEvents.count > 0);

        int before = areaEvents.count;
        comment.setValue("lead #pinned");
        check("#pinned: area hidden again", !yes(anyShown));
        check("#pinned: main row shown again", yes(mainRow));
        check("unpinning fires an event", areaEvents.count > before);

        comment.setValue("#pin");
        anyShown.Gef((uB1) pinnedRow); // row removed (track deleted)
        check("row removed: area hidden", !yes(anyShown));

        // Bitwig's own rule still counts: a hidden deactivated track stays hidden in both lists.
        m32 hiddenByBitwig = new m32(); // OR of nothing = no
        ccS pinnedButDeactivated = new ccS(hiddenByBitwig, new KNG(new Comment("#pin"), pinned));
        check("Bitwig's rule still applies", !yes(pinnedButDeactivated));
        check("stand-in unused value", shownByBitwig.getValue() == null);

        // Emergency switch of the scrolling list: "NOT pinned OR showAll"; showAll gets a "yes" if the pinned area failed.
        Comment c2 = new Comment("#pin");
        m32 showAll = new m32();
        ccS mainRow2 = new ccS(bitwigRule, new m32(new sFY(new KNG(c2, pinned)), showAll));
        Events e2 = new Events();
        mainRow2.addListener(e2);
        check("switch off: pinned track hidden in the scrolling list", !yes(mainRow2));
        showAll.beI((uB1) new ccS());
        check("switch on: pinned track shown in the scrolling list", yes(mainRow2));
        check("switch on fires an event", e2.count > 0);
    }

    // Same regex as PinRule (the probe is compiled without the mod's classes).
    private static boolean bitwigmods_PinRule_isPinned(String c) {
        return c != null && java.util.regex.Pattern.compile("(?i)#pin(?![\\p{L}\\p{N}_])").matcher(c).find();
    }

    private static void layout() throws Exception {
        // content: a frame with padding around a 40 px spacer box (a box of only spacers is 0 wide on its own)
        dXL inner = dXL.sSO();
        inner.sCA(40L);
        doV content = doV.beI(inner, 1, 1, 1, 1);
        dXL area = pinnedArea(content, egG.beI("probe divider", new SZB(0.1f, 0.1f, 0.1f, 1f)), egM.BBg().zzi());
        long contentH = height(content);
        check("content has a height", contentH > 0);
        same("area = content + line 2 + gap 20", height(area), contentH + 2 + 20);

        dXL parent = dXL.unz(1); // like aGj's box5: top to bottom, 1 px spacing
        dXL other = dXL.sSO();
        other.sCA(30L);
        doV otherFramed = doV.beI(other, 1, 1, 1, 1);
        parent.IvP(area);
        parent.IvP(otherFramed);
        long both = height(parent);

        m32 anyShown = new m32();
        doI.beI(area.Afd(), anyShown); // as the hook binds the area
        check("bound to 'no pinned row': area invisible", !area.KrW());
        same("hidden area takes no space", height(parent), height(otherFramed));

        Comment comment = new Comment("#pin");
        anyShown.beI((uB1) new KNG(comment, c -> bitwigmods_PinRule_isPinned((String) c)));
        check("a pinned row: area visible", area.KrW());
        same("shown area is back", height(parent), both);
        comment.setValue("");
        check("unpinned live: area invisible again", !area.KrW());
    }

    /** Exactly what PinnedTracksHooks.pinnedArea builds: [[content, line 2 px], gap 20 px], two backgrounds. */
    private static dXL pinnedArea(dwF content, egG lineColour, egG gapColour) {
        dXL withLine = dXL.sSO();
        withLine.IvP(content);
        withLine.sCA(2L);
        withLine.beI((ekS) lineColour);
        dXL area = dXL.sSO();
        area.IvP(withLine);
        area.sCA(20L);
        area.beI((ekS) gapColour);
        return area;
    }

    /** Lays out [[100 x 40 content, line], gap] and records what each box paints as its background. */
    private static void paintArea() throws Exception {
        dXL content = fixed(100, 40);
        egG line = egG.beI("probe line", new SZB(0f, 0f, 0f, 1f)); // black (a stand-in for the mixed bar line colour)
        dXL area = pinnedArea(content, line, egM.BBg().zzi());     // Grey 1
        dXL withLine = (dXL) content.oRH();
        area.beI(0L, 0L, 100L, 62L);                               // bounds
        call(area, dXL.class, "iK_", new Class<?>[0]);             // layout
        call(withLine, dXL.class, "iK_", new Class<?>[0]);
        same("inner box height", height(withLine), 42);
        List<String> outer = paint(area, 100, 62);
        List<String> inner = paint(withLine, 100, 42);
        List<String> expectOuter = List.of("colour 0.102,0.102,0.102", "rect 0,42,100,20", "fill"); // gap below line, full width
        List<String> expectInner = List.of("colour 0.000,0.000,0.000", "rect 0,40,100,2", "fill");  // line right below the content
        check("gap painted " + outer + " expected " + expectOuter, outer.equals(expectOuter));
        check("line painted " + inner + " expected " + expectInner, inner.equals(expectInner));
    }

    /** A widget of a fixed size (as in track-spacer's PaintProbe). */
    private static dXL fixed(long w, long h) throws Exception {
        dXL widget = new dXL() {
            @Override protected ijY nj_() { return new ijY(w, h); }
            @Override protected ijY iI_() { return new ijY(w, h); }
            @Override protected ijY mL_() { return new ijY(w, h); }
            @Override protected ijY iH_() { return new ijY(w, h); }
        };
        call(widget, dXL.class, "MgQ", new Class<?>[] {mLC.class}, mLC.beI);
        call(widget, dwF.class, "H_", new Class<?>[0]);
        return widget;
    }

    /** Calls the box's own background paint (dXL.beI(graphics)) with a graphics object that records what is drawn. */
    private static List<String> paint(dXL box, long w, long h) throws Exception {
        List<String> log = new ArrayList<>();
        Class<?> g = Class.forName("com.bitwig.graphics.ijY");
        Object graphics = Proxy.newProxyInstance(PinProbe.class.getClassLoader(), new Class<?>[] {g}, (proxy, m, a) -> {
            String n = m.getName();
            if (n.equals("ny_")) {
                return new uXa(0, 0, w, h);
            }
            if (n.equals("sCA") && a != null && a.length == 1 && a[0] instanceof SZB c) {
                log.add(String.format(java.util.Locale.ROOT, "colour %.3f,%.3f,%.3f", c.MgQ(), c.BBg(), c.unz()));
            } else if (n.equals("beI") && a != null && a.length == 4 && a[0] instanceof Long) {
                log.add("rect " + a[0] + "," + a[1] + "," + a[2] + "," + a[3]);
            } else if (n.equals("scr") && (a == null || a.length == 0)) {
                log.add("fill");
            }
            Class<?> r = m.getReturnType();
            if (r == boolean.class) return false;
            if (r == int.class) return 0;
            if (r == long.class) return 0L;
            if (r == double.class) return 0d;
            if (r == float.class) return 0f;
            return null;
        });
        call(box, dXL.class, "beI", new Class<?>[] {g}, graphics);
        return log;
    }

    private static Object call(Object target, Class<?> start, String name, Class<?>[] types, Object... values) throws Exception {
        for (Class<?> k = start; k != null; k = k.getSuperclass()) {
            try {
                java.lang.reflect.Method m = k.getDeclaredMethod(name, types);
                m.setAccessible(true);
                return m.invoke(target, values);
            } catch (NoSuchMethodException next) {
                // look in the superclass
            }
        }
        throw new NoSuchMethodException(start.getName() + "." + name);
    }

    /** A box with given min / preferred / max height (100 wide), standing in for a stretchable widget. */
    private static dXL flex(long min, long pref, long max) throws Exception {
        dXL w = new dXL() {
            @Override protected ijY iH_() { return new ijY(100, pref); } // preferred
            @Override protected ijY mL_() { return new ijY(100, min); }  // minimum
            @Override protected ijY nj_() { return new ijY(100, max); }  // maximum
            @Override protected ijY iI_() { return new ijY(100, pref); }
        };
        call(w, dXL.class, "MgQ", new Class<?>[] {mLC.class}, mLC.Gef);
        call(w, dwF.class, "H_", new Class<?>[0]);
        return w;
    }

    private static long laidOutHeight(dwF w) throws Exception {
        return (Long) call(w, dwF.class, "cBV", new Class<?>[0]);
    }

    static boolean probeUserSized = false;

    /** dYU + height hint exactly as PinnedTracksHooks.pinnedArea / AreaHeight (constants 2 + 20, min 34). */
    private static long[] areaInBox(int mode) throws Exception {
        return areaInBox(mode, 5f, false, 40);
    }

    static dYU lastResizer;
    static dwF lastScrollPart;
    static dwF lastWithLine;
    static dwF lastRows;

    /**
     * mode 0 natural, 1 dragged to 300, 2 dragged to 5. The scroll view is not buildable without the app (dVg needs
     * its theme), so it is stood in for by a box with dVg's sizes: rows with fixed height (min = pref = max) and, if
     * room, the hook's growable spacer appended below them (dVg's max = its content's max).
     */
    private static long[] areaInBox(int mode, float handle, boolean room, long rowsHeight) throws Exception {
        dXL box5 = dXL.unz(1);                          // like aGj's box5
        dXL rowsOnly = flex(rowsHeight, rowsHeight, rowsHeight);
        dXL scrollPart = dXL.sSO();
        scrollPart.IvP(rowsOnly);
        if (room) {
            dZl roomSpacer = scrollPart.sCA(0L);        // as the hook: appended, 0 px, may grow
            roomSpacer.MgQ(1L << 40);
        }
        dXL withLine = dXL.sSO();
        withLine.IvP(scrollPart);
        withLine.sCA(2L);
        dXL rows = rowsOnly;
        dXL drop = dXL.sSO();
        drop.IvP(withLine);
        drop.sCA(20L);                                  // gap 20 (line 2 above it; painting checked in paintArea)
        final dwF r = rows;
        probeUserSized = mode > 0;
        drop.Gef(new HLP() {
            public long Gef(wQ1 n) { return 34; }                                                     // min
            public long beI(wQ1 n) { return Math.max(34, r.iMb(mLC.Gef) + 22); }                      // preferred
            public long sCA(wQ1 n) { return probeUserSized ? (1L << 40) : Math.max(34, r.iMb(mLC.Gef) + 22); } // max
        });
        dYU resizer = dYU.beI(dZS.sCA);
        resizer.iMb(false);
        resizer.beI(handle);
        resizer.BCC(false);
        resizer.GwM(true);
        resizer.Hqm(false);
        resizer.beI((dAc) drop);
        if (mode == 1) { resizer.BCC(true); resizer.BBg(300L); }
        if (mode == 2) { resizer.BCC(true); resizer.BBg(5L); }
        dXL scrolling = flex(10, 2000, 100000);         // stands in for the scrolling list's view (Anf)
        box5.IvP(resizer);
        box5.IvP(scrolling);
        box5.beI(0L, 0L, 100L, 1000L);
        call(box5, dXL.class, "iK_", new Class<?>[0]);
        call(resizer, dYU.class, "iK_", new Class<?>[0]);
        call(drop, dXL.class, "iK_", new Class<?>[0]);
        call(withLine, dXL.class, "iK_", new Class<?>[0]);
        call(scrollPart, dXL.class, "iK_", new Class<?>[0]);
        lastResizer = resizer;
        lastScrollPart = scrollPart;
        lastWithLine = withLine;
        lastRows = rowsOnly;
        boolean handleOn = resizer.hdB() && drop.ohU() < drop.mSD(); // dYU.beI(eqx,...) needs both for the lower edge
        return new long[] {laidOutHeight(resizer), laidOutHeight(scrolling), handleOn ? 1 : 0};
    }

    private static void resizableArea() throws Exception {
        long[] auto = areaInBox(0);
        same("natural height = rows 40 + line/gap 22", auto[0], 62);
        same("scrolling list gets the rest (1000 - 62 - 1 spacing)", auto[1], 937);
        check("edge handle active at natural height", auto[2] == 1);
        long[] dragged = areaInBox(1);
        same("dragged height used (taller than the rows = empty space)", dragged[0], 300);
        check("edge handle still active", dragged[2] == 1);
        long[] tiny = areaInBox(2);
        same("never below the minimum", tiny[0], 34);

        // 7b: where a press starts the drag (rows 90 px, line 90..92, gap 92..112)
        same("dev.1 handle 5: only the gap's bottom", pressHits(5f), "108,110,111");
        same("handle 22 = line + gap", pressHits(22f), "91,95,100,106,108,110,111");
        // room below the rows
        areaInBox(1, 22f, false, 90);
        same("without room: scroll part stays at the rows' height", laidOutHeight(lastScrollPart), 90);
        areaInBox(1, 22f, true, 90);
        same("with room: scroll part grows (300 - 22)", laidOutHeight(lastScrollPart), 278);
        same("with room: rows stay on top", (Long) call(lastRows, dwF.class, "KLw", new Class<?>[0]), 0);
        same("with room: line at the bottom", laidOutHeight(lastWithLine) - 2, 278);
        areaInBox(0, 22f, true, 90);
        same("with room: natural height unchanged (90 + 22)", laidOutHeight(lastResizer), 112);
    }

    static HLP fixedHeight(long h) {
        return new HLP() {
            public long Gef(wQ1 n) { return h; }
            public long beI(wQ1 n) { return h; }
            public long sCA(wQ1 n) { return h; }
        };
    }

    private static dXL sized(long wPref, long hMin, long hPref, long hMax) throws Exception {
        dXL w = new dXL() {
            @Override protected ijY iH_() { return new ijY(wPref, hPref); }
            @Override protected ijY mL_() { return new ijY(wPref, hMin); }
            @Override protected ijY nj_() { return new ijY(wPref >= 100 ? 100000 : wPref, hMax); } // a bar: fixed width (its thickness)
            @Override protected ijY iI_() { return new ijY(wPref, hPref); }
        };
        call(w, dXL.class, "MgQ", new Class<?>[] {mLC.class}, mLC.Gef);
        call(w, dwF.class, "H_", new Class<?>[0]);
        return w;
    }

    private static long pos(dwF w, String getter) throws Exception {
        return (Long) call(w, dwF.class, getter, new Class<?>[0]);
    }

    /** Builds what columnsWithBar builds, lays it out, returns {pinned bar y in column, h, Bitwig bar y, h, column x, w}. */
    private static long[] barColumn(long top, long pinnedH, long gap) throws Exception {
        dXL columns = sized(600, 10, 300, 100000);          // aZJ's columns (LYs)
        dXL bitwigBar = sized(10, 10, 100, 1L << 40);       // stands in for aZJ's dUo: 10 wide, stretches
        bitwigBar.beI(JDx.Gef);
        dXL pinnedBar = sized(10, 10, 100, 1L << 40);
        dXL holder = dXL.sSO();
        holder.IvP(pinnedBar);
        holder.Gef(fixedHeight(pinnedH));
        dXL bars = dXL.sSO();
        dZl t = bars.sCA(top);
        t.MgQ(top);
        bars.IvP(holder);
        dZl m = bars.sCA(gap);
        m.MgQ(gap);
        bars.IvP(bitwigBar);
        bars.beI(JDx.Gef);
        dZo over = dZo.beI(new dwF[] {columns, bars});
        over.beI(0L, 0L, 600L, 300L);
        call(over, dZo.class, "iK_", new Class<?>[0]);
        call(bars, dXL.class, "iK_", new Class<?>[0]);
        call(holder, dXL.class, "iK_", new Class<?>[0]);
        long pinnedY = pinnedH > 0 ? pos(holder, "KLw") + pos(pinnedBar, "KLw") : -1;
        return new long[] {pinnedY, pinnedH > 0 ? laidOutHeight(pinnedBar) : 0, pos(bitwigBar, "KLw"), laidOutHeight(bitwigBar),
                pos(bars, "um"), pos(bars, "rtK")};
    }

    private static void scrollBarColumn() throws Exception {
        long[] none = barColumn(0, 0, 0);
        same("all 0: Bitwig's bar from the top", none[2], 0);
        same("all 0: Bitwig's bar full height", none[3], 300);
        same("bar column at the right edge", none[4], 590);
        same("bar column as wide as the bar", none[5], 10);
        long[] placed = barColumn(30, 80, 22);
        same("pinned bar at the pinned area's top", placed[0], 30);
        same("pinned bar as tall as the pinned scroll view", placed[1], 80);
        same("Bitwig's bar starts at the lower area", placed[2], 132);
        same("Bitwig's bar takes the rest", placed[3], 168);
        // Dix is only a minimum: a stretchable widget with Dix(80) in a 300 px box is not 80 px tall
        dXL holder = dXL.sSO();
        holder.IvP(sized(10, 10, 100, 1L << 40));
        holder.Gef(new Dix(80));
        dXL box = dXL.sSO();
        box.IvP(holder);
        box.beI(0L, 0L, 10L, 300L);
        call(box, dXL.class, "iK_", new Class<?>[0]);
        check("Dix is only a minimum (not a fixed height)", laidOutHeight(holder) != 80);
    }

    /** Copy of PinnedTracksHooks.BarLayer's logic (the probe can't load the mod's classes). */
    static final class LayerCopy extends dXL {
        dwF columns, pinnedBar, bitwigBar, pinnedScroll, lowerScroll;
        boolean pinnedShown;

        @Override
        protected void iK_() {
            super.iK_();
            long w = rtK(), h = cBV();
            long py = -1, ph = 0, ly = -1;
            if (pinnedShown) {
                py = yInCopy(columns, pinnedScroll);
                ph = pinnedScroll.cBV();
                ly = yInCopy(columns, lowerScroll);
            }
            if (py >= 0 && ph > 0 && ly >= py + ph && ly < h) {
                pinnedBar.beI(0L, py, w, ph);
                bitwigBar.beI(0L, ly, w, h - ly);
            } else {
                pinnedBar.beI(0L, 0L, 0L, 0L);
                bitwigBar.beI(0L, 0L, w, h);
            }
        }
    }

    static long yInCopy(dwF ancestor, dwF widget) {
        long y = 0;
        for (dwF w = widget; w != null; w = w.oRH()) {
            if (w == ancestor) {
                return y;
            }
            y += w.KLw();
        }
        return -1;
    }

    private static long[] layerCase(boolean pinnedShown) throws Exception {
        dXL columns = dXL.sSO();                              // the columns, with the timeline's two scroll views
        dZl rulerAndGlobal = columns.sCA(30L);
        rulerAndGlobal.MgQ(30L);
        dXL pinnedScroll = sized(600, 80, 80, 80);
        columns.IvP(pinnedScroll);
        dZl lineGap = columns.sCA(22L);
        lineGap.MgQ(22L);
        dXL lowerScroll = sized(600, 10, 400, 100000);
        columns.IvP(lowerScroll);
        dXL pinnedBar = sized(12, 10, 100, 1L << 40);
        dXL bitwigBar = sized(12, 10, 100, 1L << 40);
        LayerCopy layer = new LayerCopy();
        call(layer, dXL.class, "MgQ", new Class<?>[] {mLC.class}, mLC.Gef);
        call(layer, dwF.class, "H_", new Class<?>[0]);
        layer.columns = columns;
        layer.pinnedBar = pinnedBar;
        layer.bitwigBar = bitwigBar;
        layer.pinnedScroll = pinnedScroll;
        layer.lowerScroll = lowerScroll;
        layer.pinnedShown = pinnedShown;
        layer.IvP(pinnedBar);
        layer.IvP(bitwigBar);
        layer.beI(JDx.Gef);
        dZo over = dZo.beI(new dwF[] {columns, layer});
        over.beI(0L, 0L, 600L, 300L);
        call(over, dZo.class, "iK_", new Class<?>[0]);
        call(columns, dXL.class, "iK_", new Class<?>[0]);
        call(layer, dXL.class, "iK_", new Class<?>[0]); // the layer's own layout (after the columns')
        return new long[] {pos(layer, "um"), pos(layer, "rtK"), pos(pinnedBar, "KLw"), laidOutHeight(pinnedBar),
                pos(bitwigBar, "KLw"), laidOutHeight(bitwigBar), pos(pinnedBar, "rtK")};
    }

    private static void barLayer() throws Exception {
        long[] split = layerCase(true);
        same("layer at the right edge", split[0], 588);
        same("layer as wide as a bar", split[1], 12);
        same("pinned bar along the pinned scroll view (y)", split[2], 30);
        same("pinned bar along the pinned scroll view (h)", split[3], 80);
        same("pinned bar has the bar's width", split[6], 12);
        same("arranger's bar starts at the lower scroll view", split[4], 132);
        same("arranger's bar down to the bottom", split[5], 168);
        long[] none = layerCase(false);
        same("no pinned area: arranger's bar from the top", none[4], 0);
        same("no pinned area: arranger's bar full height", none[5], 300);
        same("no pinned area: pinned bar 0 px", none[3], 0);
    }

    /** The y positions (of a sample) where a left press without modifiers makes the area's dYU start a drag. */
    private static String pressHits(float handle) throws Exception {
        areaInBox(0, handle, true, 90);
        StringBuilder hits = new StringBuilder();
        for (long y : new long[] {10, 85, 89, 91, 95, 100, 106, 108, 110, 111}) {
            if (lastResizer.beI(eqx.beI, 50.0, (double) y, eqw.sCA, 1) != null) {
                hits.append(hits.length() == 0 ? "" : ",").append(y);
            }
        }
        return hits.toString();
    }

    private static void same(String what, String actual, String expected) {
        if (!expected.equals(actual)) {
            failures++;
            System.out.println("FAIL: " + what + ": expected " + expected + " got " + actual);
        }
    }

    private static void colour() {
        SZB mixed = new SZB(0.15f, 0.16f, 0.17f, 1f);
        egG c = egG.beI("probe divider colour", mixed);
        float step = 1f / 255f; // Bitwig stores colours with 8 bits per channel
        SZB back = c.PJ3();
        check("fixed colour keeps its value", back != null && Math.abs(back.MgQ() - 0.15f) <= step
                && Math.abs(back.BBg() - 0.16f) <= step && Math.abs(back.unz() - 0.17f) <= step && Math.abs(back.Anf() - 1f) <= step);
        SZB painted = c.beI((dwF) null); // what a widget paints with (no widget needed for a fixed colour)
        check("painted colour = fixed colour", painted != null && Math.abs(painted.MgQ() - back.MgQ()) < 1e-6);
    }

    /** The classes PinnedTracksHooks.isColumn() checks with instanceof, read from the BUILT mod class. */
    private static Set<String> handledColumns(String hooksClass) throws Exception {
        Set<String> handled = new TreeSet<>();
        ClassModel m = ClassFile.of().parse(Files.readAllBytes(Path.of(hooksClass)));
        for (MethodModel mm : m.methods()) {
            if (mm.methodName().stringValue().equals("isColumn") && mm.code().isPresent()) {
                for (CodeElement ce : mm.code().get()) {
                    if (ce instanceof TypeCheckInstruction t) {
                        handled.add(t.type().asInternalName());
                    }
                }
            }
        }
        return handled;
    }

    private static void columns(String jar, String hooksClass) throws Exception {
        if (jar == null || hooksClass == null) {
            failures++;
            System.out.println("FAIL: columns: paths to bitwig.jar and the built PinnedTracksHooks.class missing");
            return;
        }
        Set<String> HANDLED = handledColumns(hooksClass);
        check("mod's column list read", !HANDLED.isEmpty());
        Map<String, String> superOf = new HashMap<>();
        Map<String, ClassModel> models = new HashMap<>();
        try (ZipFile z = new ZipFile(jar)) {
            for (var e : Collections.list(z.entries())) {
                if (!e.getName().endsWith(".class")) {
                    continue;
                }
                try {
                    ClassModel m = ClassFile.of().parse(z.getInputStream(e).readAllBytes());
                    superOf.put(m.thisClass().asInternalName(), m.superclass().map(c -> c.asInternalName()).orElse(""));
                    String n = m.thisClass().asInternalName();
                    if (n.equals("bCf") || n.startsWith("aG") || n.equals("dKm") || n.equals("aZJ") || n.equals("aZD") || n.equals("dVg")) {
                        models.put(n, m);
                    }
                } catch (Exception ignored) {
                    // not a class we can read: can't be a column
                }
            }
        }
        Set<String> concrete = new TreeSet<>();
        for (String c : superOf.keySet()) {
            for (String k = superOf.get(c); k != null && !k.isEmpty(); k = superOf.get(k)) {
                if (k.equals("aGj")) {
                    if (!Modifier.isAbstract(Class.forName(c.replace('/', '.'), false, PinProbe.class.getClassLoader()).getModifiers())) {
                        concrete.add(c);
                    }
                    break;
                }
            }
        }
        check("arranger columns found", !concrete.isEmpty());
        for (String c : concrete) {
            check("arranger column " + c + " is handled by the mod", HANDLED.contains(c));
        }
        for (String c : HANDLED) {
            check("handled column " + c + " exists in this Bitwig", concrete.contains(c));
        }
        System.out.println("arranger columns: " + concrete + ", handled by the mod: " + HANDLED);

        // 5. reads of bCf.Anf outside the builder
        Set<String> anfReaders = new TreeSet<>();
        for (MethodModel mm : models.get("bCf").methods()) {
            String sig = mm.methodName().stringValue() + mm.methodType().stringValue();
            if (sig.equals("Gef(Lcom/bitwig/flt/document/core/iface/uVN;LaZD;)V") || mm.code().isEmpty()) {
                continue; // the builder (creates it, only when HOV())
            }
            for (CodeElement ce : mm.code().get()) {
                if (ce instanceof FieldInstruction f && f.owner().asInternalName().equals("bCf") && f.name().stringValue().equals("Anf")) {
                    anfReaders.add(sig);
                }
            }
        }
        Set<String> guarded = Set.of(
                "beI(LdKT;)Lcom/bitwig/flt/document/core/iface/clipboard/track/TrackInsertionPoint;",
                "beI(DDLdKT;)Lcom/bitwig/flt/document/core/iface/clipboard/track/TrackInsertionPoint;");
        check("bCf reads the effect box only in the guarded drop methods " + anfReaders, guarded.containsAll(anfReaders));
        System.out.println("bCf.Anf read in: " + anfReaders);
        // the mod replaces IDq() (number of effect tracks) at 3 + 1 call sites in those methods: no more, no less
        Map<String, Integer> idq = new HashMap<>();
        for (MethodModel mm : models.get("bCf").methods()) {
            String sig = mm.methodName().stringValue() + mm.methodType().stringValue();
            if (!guarded.contains(sig) || mm.code().isEmpty()) {
                continue;
            }
            int n = 0;
            for (CodeElement ce : mm.code().get()) {
                if (ce instanceof InvokeInstruction ii && ii.name().stringValue().equals("IDq")
                        && ii.owner().asInternalName().equals("com/bitwig/flt/document/core/iface/uVN")) {
                    n++;
                }
            }
            idq.put(sig.startsWith("beI(DD") ? "inner" : "outer", n);
        }
        check("IDq() call sites in the drop methods are 3 + 1 (as hooked) " + idq,
                Integer.valueOf(3).equals(idq.get("outer")) && Integer.valueOf(1).equals(idq.get("inner")));

        // 6. top-level list factories called by the columns outside kwH()
        Set<String> outside = new TreeSet<>();
        for (String col : concrete) {
            for (String k = col; k != null && !k.equals("aGj") && models.containsKey(k); k = superOf.get(k)) {
                for (MethodModel mm : models.get(k).methods()) {
                    String name = mm.methodName().stringValue();
                    if (name.equals("kwH") || mm.code().isEmpty()) {
                        continue;
                    }
                    for (CodeElement ce : mm.code().get()) {
                        if (ce instanceof InvokeInstruction ii && ii.opcode() == java.lang.classfile.Opcode.INVOKESTATIC) {
                            String ret = ii.typeSymbol().returnType().descriptorString();
                            if (ret.startsWith("L") && extendsClass(superOf, ret.substring(1, ret.length() - 1), "bCf")) {
                                outside.add(k + "." + name + " -> " + ii.owner().asInternalName());
                            }
                        }
                    }
                }
            }
        }
        // aGa.Gef -> bDO: handled (slot-grid-main). aGa.beI -> bDY: the Global row of the launcher column
        // (bDY.ocs() = false: no tracks, VsA() = true: only the Global row), shows no tracks, nothing to filter.
        Set<String> handledOutside = Set.of("aGa.Gef -> bDO", "aGa.beI -> bDY");
        check("track lists built outside kwH() are all handled " + outside, handledOutside.containsAll(outside));
        System.out.println("lists built outside kwH(): " + outside);

        // 8. Xit(): only aGq overrides it, returning true (the hook passes "column is aGq" instead of calling it)
        Set<String> xitOverrides = new TreeSet<>();
        for (String c : models.keySet()) {
            for (MethodModel mm : models.get(c).methods()) {
                if (mm.methodName().stringValue().equals("Xit") && mm.methodType().stringValue().equals("()Z") && !c.equals("aGj")) {
                    boolean returnsTrue = false;
                    for (CodeElement ce : mm.code().get()) {
                        if (ce instanceof java.lang.classfile.instruction.ConstantInstruction k && k.opcode() == java.lang.classfile.Opcode.ICONST_1) {
                            returnsTrue = true;
                        }
                    }
                    xitOverrides.add(c + (returnsTrue ? "=true" : "=?"));
                }
            }
        }
        check("only aGq overrides Xit(), with true " + xitOverrides, xitOverrides.equals(Set.of("aGq=true")));
        // qaW() once per drop method
        Map<String, Integer> qaw = new HashMap<>();
        for (MethodModel mm : models.get("bCf").methods()) {
            String sig = mm.methodName().stringValue() + mm.methodType().stringValue();
            if (!guarded.contains(sig)) {
                continue;
            }
            int n = 0;
            for (CodeElement ce : mm.code().get()) {
                if (ce instanceof InvokeInstruction ii && ii.name().stringValue().equals("qaW")) {
                    n++;
                }
            }
            qaw.put(sig.startsWith("beI(DD") ? "inner" : "outer", n);
        }
        check("qaW() once in each drop method (as hooked) " + qaw,
                Integer.valueOf(1).equals(qaw.get("outer")) && Integer.valueOf(1).equals(qaw.get("inner")));
        // dKm: one abstract method (the pinned area's drop box implements just that)
        int abstracts = 0;
        for (java.lang.reflect.Method m : Class.forName("dKm").getDeclaredMethods()) {
            if (Modifier.isAbstract(m.getModifiers())) {
                abstracts++;
            }
        }
        same("dKm abstract methods", abstracts, 1);

        // 8c (dev.6): only track drag data (PPR) pins/unpins; device and clip data are WNY (droppable on track
        // insertion points) but not PPR
        check("PPR (track data) is WNY", Class.forName("com.bitwig.flt.document.core.iface.clipboard.track.WNY")
                .isAssignableFrom(Class.forName("com.bitwig.flt.document.core.iface.clipboard.track.PPR")));
        for (String other : new String[] {"com.bitwig.flt.document.core.iface.clipboard.device.JSA",
                "com.bitwig.flt.document.core.iface.clipboard.device.qAF", "com.bitwig.flt.document.core.iface.clipboard.clip.YEs"}) {
            Class<?> c = Class.forName(other, false, PinProbe.class.getClassLoader());
            check(other + " is not track data (PPR)",
                    !Class.forName("com.bitwig.flt.document.core.iface.clipboard.track.PPR").isAssignableFrom(c));
        }

        // 8b
        check("aZJ.XzC() (insertion line clip) is taken from aGq.rcd() (the scrolling view)",
                calls(models.get("aZJ"), "XzC", "()Lcom/bitwig/base/geom/uXa;", "aGq", "rcd") == 1);
        same("aZD.beI(ijY, OUi) calls XzC() once", calls(models.get("aZD"), "beI", "(Lcom/bitwig/graphics/ijY;LOUi;)V", "aZD", "XzC"), 1);
        same("aZD.beI(ijY, OUi) calls beI(OUi) once", calls(models.get("aZD"), "beI", "(Lcom/bitwig/graphics/ijY;LOUi;)V", "aZD", "beI"), 1);
        check("dVg.iK_ writes visible/content into its model (dUD.beI(JJ))", calls(models.get("dVg"), "iK_", "()V", "dUD", "beI") >= 1);
    }

    /** How often the method m (name + descriptor) of the class calls owner.name (any descriptor). */
    private static int calls(ClassModel model, String m, String desc, String owner, String name) {
        int n = 0;
        for (MethodModel mm : model.methods()) {
            if (mm.methodName().stringValue().equals(m) && mm.methodType().stringValue().equals(desc) && mm.code().isPresent()) {
                for (CodeElement ce : mm.code().get()) {
                    if (ce instanceof InvokeInstruction ii && ii.owner().asInternalName().equals(owner) && ii.name().stringValue().equals(name)) {
                        n++;
                    }
                }
            }
        }
        return n;
    }

    private static boolean extendsClass(Map<String, String> superOf, String c, String base) {
        for (String k = c; k != null && !k.isEmpty(); k = superOf.get(k)) {
            if (k.equals(base)) {
                return true;
            }
        }
        return false;
    }

    private static long height(dwF widget) {
        String s = widget.jzF().toString(); // preferred size, LongSize[width=..,height=..]
        return Long.parseLong(s.substring(s.indexOf("height=") + 7, s.indexOf(']')));
    }

    private static void check(String name, boolean ok) {
        if (!ok) {
            failures++;
            System.out.println("FAIL: " + name);
        }
    }

    private static void same(String name, long actual, long expected) {
        if (actual != expected) {
            failures++;
            System.out.println("FAIL: " + name + ": expected " + expected + " got " + actual);
        }
    }
}
