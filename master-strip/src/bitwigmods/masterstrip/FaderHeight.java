package bitwigmods.masterstrip;

/** The height of the strip's volume section: shared by all windows, kept while Bitwig runs. */
final class FaderHeight {
    static final long DEFAULT_PX = 520L;
    static final long MIN_PX = 150L;
    static final long NO_LIMIT_PX = 100_000L;

    private volatile long height = DEFAULT_PX;

    void drag(long wanted) {
        height = Math.max(MIN_PX, Math.min(NO_LIMIT_PX, wanted));
    }

    long preferred() {
        return height;
    }
}
