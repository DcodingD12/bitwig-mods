import com.bitwig.base.geom.ijY;
import com.bitwig.base.geom.mLC;

/**
 * Layout test of master-strip's resizable volume section with Bitwig's REAL widget classes (installed bitwig.jar,
 * read only, no UI). The channel is a stand-in: [header 46, devices (stretchy), io 40, the section, colour bar 6]
 * like the mixer's column (bEG); the volume section is a stand-in with the sizes Bitwig gives it (min 120,
 * max 480). The section is built like MasterStripHooks.resizable. Bitwig 6.1.7 names.
 *
 *   sh tools/probe-master.sh
 */
public final class MasterProbe {
    static long preferred = 520;
    static final float WEIGHT = 100f;         // MasterStripHooks.FADER_WEIGHT

    /** {section height, volume height, devices height, largest height a drag may reach}. */
    private static long[] layOut(long channelHeight, long drag) throws Exception {
        preferred = 520;
        dXL volume = flex(120, 120, 480);
        dXL box = dXL.sSO();
        box.sCA(8L);
        volume.Gef(rule(142, 142, 100_000));
        box.IvP(volume);
        box.Gef(dragRange());
        dYU resizer = dYU.beI(dZS.Gef);
        resizer.iMb(false);
        resizer.beI(8f);
        resizer.BCC(false);
        resizer.GwM(true);
        resizer.Hqm(false);
        resizer.beI((dAc) box);
        resizer.Gef(rule(120, 120, 480));   // Bitwig's own rule, applied by the mixer ...
        resizer.Gef(sectionHeight());       // ... and replaced by the mod
        dXL channel = dXL.sSO();
        dXL devices = flex(60, 120, 100_000);
        channel.IvP(flex(46, 46, 46));
        channel.IvP(devices);
        channel.IvP(flex(40, 40, 40));
        channel.beI(resizer, 2f);               // Bitwig adds its volume section with weight 2
        drZ group = new drZ();                  // ... and puts it into a size group with the hidden side's section,
        group.beI(resizer);                     // which caps its height
        group.beI(flex(120, 120, 360));
        group.Gef(resizer);                     // the mod takes its section out of the group
        dXK.beI(resizer, WEIGHT);               // ... and gives it the larger weight
        channel.IvP(flex(6, 6, 6));
        lay(channel, resizer, box, channelHeight);
        if (drag > 0) {                     // the mod's setFaderHeight, after the dYU switched its own size on
            resizer.BCC(true);
            resizer.BBg(drag);
            preferred = drag;
            box.Gef(dragRange());
            resizer.Gef(sectionHeight());
            resizer.BCC(false);
            lay(channel, resizer, box, channelHeight);
        }
        long dragMax = (Long) call(resizer, dYU.class, "Anf", new Class<?>[] {long.class}, 900L);
        return new long[] {height(resizer), height(volume), height(devices), dragMax};
    }

    private static void lay(dXL channel, dYU resizer, dXL box, long h) throws Exception {
        channel.beI(0L, 0L, 170L, h);
        call(channel, dXL.class, "iK_", new Class<?>[0]);
        call(resizer, dYU.class, "iK_", new Class<?>[0]);
        call(box, dXL.class, "iK_", new Class<?>[0]);
    }

    public static void main(String[] args) throws Exception {
        for (long[] c : new long[][] {{1200, 0}, {1200, 800}, {1200, 200}, {500, 0}, {500, 900}}) {
            long[] r = layOut(c[0], c[1]);
            System.out.println("channel " + c[0] + ", dragged " + c[1] + ": section " + r[0] + ", volume " + r[1]
                    + ", devices " + r[2] + ", a drag to 900 gives " + r[3]);
            if (c[0] == 1200) {
                long want = c[1] == 0 ? 520 : c[1];
                if (r[0] != want || r[1] != want - 8) {
                    throw new AssertionError("section should be " + want + " with a volume of " + (want - 8));
                }
            } else if (r[0] + r[2] + 92 > c[0]) {
                throw new AssertionError("channel content higher than the channel");
            }
            if (r[3] != 900) {
                throw new AssertionError("a drag upwards is cut off");
            }
        }
        System.out.println("MASTER_PROBE_OK");
    }

    private static long height(dwF w) throws Exception {
        return (Long) call(w, dwF.class, "cBV", new Class<?>[0]);
    }

    private static HLP rule(long min, long pref, long max) {
        return new HLP() {
            public long Gef(wQ1 n) { return min; }
            public long beI(wQ1 n) { return pref; }
            public long sCA(wQ1 n) { return max; }
        };
    }

    private static HLP sectionHeight() {
        return new HLP() {
            public long Gef(wQ1 n) { return 150; }
            public long beI(wQ1 n) { return preferred; }
            public long sCA(wQ1 n) { return preferred; }
        };
    }

    private static HLP dragRange() {
        return new HLP() {
            public long Gef(wQ1 n) { return 150; }
            public long beI(wQ1 n) { return preferred; }
            public long sCA(wQ1 n) { return 100_000; }
        };
    }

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
}
