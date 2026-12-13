package bitwigmods.metercolors;

/** The settings' meaning, without Bitwig classes: colours and where they sit in the meter's gradient. */
public final class MeterModel {
    /** Zones from the top of the meter down. */
    public static final int TOP = 0, MIDDLE = 1, BOTTOM = 2;

    /** Names of the fixed colours; the dropdown's last entry after them is "own colour". Positions are stored. */
    static final String[] NAMES = {"Rot", "Orange", "Gelb", "Grün", "Türkis", "Blau", "Violett", "Pink", "Weiß"};
    /** Hue (0-360), saturation and brightness (0-100) of each. */
    static final int[][] HSB = {{3, 100, 100}, {37, 96, 100}, {48, 90, 100}, {131, 65, 85}, {170, 75, 90},
            {206, 58, 98}, {265, 60, 100}, {330, 65, 100}, {0, 0, 96}};
    static final int OWN = NAMES.length;

    /** The first gradient call of Bitwig's this mod replaces, and how many follow. */
    static final int STOPS = 9;
    private static final int[] ZONES = {TOP, TOP, TOP, TOP, MIDDLE, MIDDLE, BOTTOM, BOTTOM, BOTTOM};

    private MeterModel() {
    }

    static int zone(int stop) {
        return ZONES[stop];
    }

    /** 0xRRGGBB of a hue, saturation and brightness. */
    static int rgb(int hue, int saturation, int brightness) {
        double s = saturation / 100.0, v = brightness / 100.0;
        int result = 0;
        for (int n : new int[] {5, 3, 1}) {
            double k = (n + hue / 60.0) % 6;
            double channel = v - v * s * Math.max(0, Math.min(Math.min(k, 4 - k), 1));
            result = result << 8 | (int) Math.round(channel * 255);
        }
        return result;
    }

    /** Bitwig's meter scale (aFL.sCA of the amplitude), counted from the top: 0 is the top, 1 the bottom. */
    static double position(double decibels) {
        double half = Math.pow(10, decibels / 20) * 0.5;
        return 1 - Math.pow(half, 1 / (2.6 + 3.4 * Math.pow(half, 0.3333)));
    }

    /**
     * The gradient positions of the replaced calls, never decreasing.
     *
     * @param redDb    the top colour starts here
     * @param orangeDb the middle colour starts here; kept at least 1 dB under redDb
     * @param blend    0 (hard edge) to 100 (very soft)
     */
    static double[] positions(int redDb, int orangeDb, int blend) {
        double red = position(redDb);
        double orange = position(Math.min(orangeDb, redDb - 1));
        double half = Math.max(0.0005, Math.min(blend / 1000.0, (orange - red) / 2));
        double low = orange + half;
        return new double[] {0, red - half, red - half, red - half, red + half, orange - half, low,
                Math.max(0.8, low), 1};
    }
}
