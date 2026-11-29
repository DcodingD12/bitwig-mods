package bitwigmods.masterstrip;

public final class FaderHeightTest {
    public static void main(String[] args) {
        FaderHeight h = new FaderHeight();
        check(h.preferred() == 520, "starts at the default");
        h.drag(800);
        check(h.preferred() == 800, "a dragged height is used");
        h.drag(10);
        check(h.preferred() == FaderHeight.MIN_PX, "never below the minimum");
        h.drag(Long.MAX_VALUE);
        check(h.preferred() == FaderHeight.NO_LIMIT_PX, "never above the limit");
        System.out.println("FADER_HEIGHT_TEST_OK");
    }

    private static void check(boolean ok, String what) {
        if (!ok) {
            throw new AssertionError(what);
        }
    }
}
