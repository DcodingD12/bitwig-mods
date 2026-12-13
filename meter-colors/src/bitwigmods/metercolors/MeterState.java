package bitwigmods.metercolors;

import bml.api.Bml;

/** The values kept in the mod's settings, and what the meter draws with them (rebuilt after each change). */
final class MeterState {
    static final Bml.Mod MOD = Bml.mod("meter-colors");

    /** What one repaint needs. */
    record Look(double[] positions, int[] rgb) {
    }

    private static volatile Look look;

    private MeterState() {
    }

    static int get(String key, int fallback) {
        return MOD.settings().getInt(key, fallback);
    }

    static void put(String key, int value) {
        MOD.settings().putInt(key, value);
        look = null;
    }

    static int choice(int zone) {
        int[] defaults = {0, 1, 3}; // Rot, Orange, Grün
        return Math.max(0, Math.min(MeterModel.OWN, get("color_" + zone, defaults[zone])));
    }

    /** Own colour of a zone: part 0 hue, 1 saturation, 2 brightness. Starts as the zone's default colour. */
    static int own(int zone, int part) {
        int[] defaults = {0, 1, 3};
        return get("own_" + zone + "_" + part, MeterModel.HSB[defaults[zone]][part]);
    }

    static int redDb() {
        return get("red_db", -6);
    }

    static int orangeDb() {
        return get("orange_db", -12);
    }

    static int blend() {
        return get("blend", 50);
    }

    static Look look() {
        Look now = look;
        if (now == null) {
            int[] rgb = new int[3];
            for (int zone = 0; zone < 3; zone++) {
                int choice = choice(zone);
                int[] c = choice < MeterModel.OWN ? MeterModel.HSB[choice]
                        : new int[] {own(zone, 0), own(zone, 1), own(zone, 2)};
                rgb[zone] = MeterModel.rgb(c[0], c[1], c[2]);
            }
            look = now = new Look(MeterModel.positions(redDb(), orangeDb(), blend()), rgb);
        }
        return now;
    }
}
