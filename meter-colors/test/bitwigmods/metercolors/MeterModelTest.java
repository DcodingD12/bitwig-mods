package bitwigmods.metercolors;

public final class MeterModelTest {
    public static void main(String[] args) {
        check(MeterModel.rgb(0, 0, 100) == 0xFFFFFF, "white");
        check(MeterModel.rgb(0, 100, 100) == 0xFF0000, "red");
        check(MeterModel.rgb(120, 100, 100) == 0x00FF00, "green");
        check(MeterModel.rgb(360, 100, 100) == 0xFF0000, "hue 360");
        check(Math.abs(MeterModel.position(-6) - 0.253) < 0.002, "-6 dB");
        check(Math.abs(MeterModel.position(-12) - 0.383) < 0.002, "-12 dB");
        for (int red = -39; red <= 0; red++) {
            for (int orange = -40; orange <= -1; orange++) {
                for (int blend : new int[] {0, 50, 100}) {
                    double[] p = MeterModel.positions(red, orange, blend);
                    check(p.length == MeterModel.STOPS, "count");
                    double last = 0;
                    for (double x : p) {
                        check(x >= last && x <= 1, "order " + red + " " + orange + " " + blend + " " + x);
                        last = x;
                    }
                }
            }
        }
        System.out.println("MeterModelTest OK");
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }
}
