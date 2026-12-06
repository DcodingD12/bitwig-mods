package bitwigmods.newtrackoutput;

import java.util.regex.Pattern;

/** The rules of the mod, without any Bitwig class (tested on its own). */
public final class OutputRule {
    /** In a track comment: new tracks are sent to this track. Saved with the project. */
    public static final String TAG = "#newtracks";
    private static final String WORD = "(?<![\\w#])#newtracks(?![\\w-])";
    private static final Pattern FIND = Pattern.compile(WORD, Pattern.CASE_INSENSITIVE);
    /** The tag with one space next to it, so removing it leaves no gap behind. */
    private static final Pattern REMOVE =
            Pattern.compile(" " + WORD + "|" + WORD + " ?", Pattern.CASE_INSENSITIVE);

    /** In a track comment: this effect track is the Pre-Master. */
    public static final String PREMASTER_TAG = "#premaster";
    private static final Pattern PREMASTER =
            Pattern.compile("(?<![\\w#])#premaster(?![\\w-])", Pattern.CASE_INSENSITIVE);

    private OutputRule() {
    }

    public static boolean isPremaster(String comment) {
        return comment != null && PREMASTER.matcher(comment).find();
    }

    /**
     * Where a new effect track goes, so the Pre-Master stays the last one.
     *
     * @param wanted    the position Bitwig chose
     * @param premaster the Pre-Master's position among the effect tracks, -1 if there is none
     */
    public static int effectIndex(int wanted, int premaster) {
        return premaster >= 0 && wanted > premaster ? premaster : wanted;
    }

    public static boolean isTarget(String comment) {
        return comment != null && FIND.matcher(comment).find();
    }

    public static String withTag(String comment) {
        if (comment == null || comment.isEmpty()) {
            return TAG;
        }
        return isTarget(comment) ? comment : comment + " " + TAG;
    }

    public static String withoutTag(String comment) {
        return comment == null ? "" : REMOVE.matcher(comment).replaceAll("");
    }

    /**
     * Whether a track that is being put into the project counts as new.
     *
     * @param fresh          made by Bitwig's track factory (see the hooks)
     * @param known          the track was part of the project before (a move, not an arrival)
     * @param outputIsMaster its output is the default one, the master
     */
    public static boolean arrives(boolean fresh, boolean known, boolean outputIsMaster) {
        return fresh || (!known && outputIsMaster);
    }

    /**
     * @param fresh     the track counts as new (see {@link #arrives})
     * @param topLevel  it goes into the project's top level, not into a group
     * @param hasTarget a track is tagged as the target
     * @param isTarget  the new track is the target itself
     */
    public static boolean redirect(boolean fresh, boolean topLevel, boolean hasTarget, boolean isTarget) {
        return fresh && topLevel && hasTarget && !isTarget;
    }
}
