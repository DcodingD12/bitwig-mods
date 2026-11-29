package bitwigmods.mixerhide;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Decides whether a track is hidden in the mixer, adds or removes the tag "#mixhide" in a track's comment,
 * and decides what a click on the eye does. Plain Java, no Bitwig classes, so it can be tested alone.
 *
 * A track is hidden when its comment contains the word "#mixhide" (any case).
 */
public final class HideRule {
    public static final String TAG = "#mixhide";

    private static final Pattern PATTERN = Pattern.compile("(?i)#mixhide(?![\\p{L}\\p{N}_])");

    private HideRule() {
    }

    public static boolean isHidden(String comment) {
        return comment != null && PATTERN.matcher(comment).find();
    }

    /** The comment with " #mixhide" added at the end, or unchanged if it's already there. */
    public static String withTag(String comment) {
        if (comment == null || comment.isEmpty()) {
            return TAG;
        }
        return isHidden(comment) ? comment : comment + " " + TAG;
    }

    /** The comment with every "#mixhide" removed (and one space next to each), the rest unchanged. */
    public static String withoutTag(String comment) {
        if (comment == null) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        Matcher m = PATTERN.matcher(comment);
        int last = 0;
        while (m.find()) {
            int start = m.start();
            int end = m.end();
            if (start > last && comment.charAt(start - 1) == ' ') {
                start--;                     // "text #mixhide" -> "text"
            } else if (end < comment.length() && comment.charAt(end) == ' ') {
                end++;                       // "#mixhide text" -> "text"
            }
            out.append(comment, last, start);
            last = end;
        }
        out.append(comment, last, comment.length());
        return out.toString();
    }

    /**
     * For Undo/Redo: the comment being written back, but hidden or not as the track is now.
     */
    public static String keepTag(String written, String current) {
        if (isHidden(written) == isHidden(current)) {
            return written;
        }
        return isHidden(current) ? withTag(written) : withoutTag(written);
    }

    /** What a click on the eye does: hide these tracks, or show them again. */
    public record Click<T>(boolean hide, List<T> tracks) {
    }

    /**
     * Selected tracks that are visible get hidden. If none is visible, the selected hidden ones are shown.
     * With no hideable track selected at all, every hidden track of the project is shown.
     */
    public static <T> Click<T> click(List<T> selected, List<T> all, Predicate<T> hidden) {
        List<T> visible = new ArrayList<>(selected);
        visible.removeIf(hidden);
        if (!visible.isEmpty()) {
            return new Click<>(true, visible);
        }
        List<T> back = new ArrayList<>(selected.isEmpty() ? all : selected);
        back.removeIf(hidden.negate());
        return new Click<>(false, back);
    }
}
