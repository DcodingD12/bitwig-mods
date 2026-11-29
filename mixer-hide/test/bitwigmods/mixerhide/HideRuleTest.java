package bitwigmods.mixerhide;

import java.util.List;
import java.util.Set;

public final class HideRuleTest {
    private static int checks;

    public static void main(String[] args) {
        check(!HideRule.isHidden(null), "null");
        check(!HideRule.isHidden("#mixhidden"), "longer word");
        check(HideRule.isHidden("Bass #MixHide"), "any case");
        check(HideRule.withTag("").equals("#mixhide"), "empty");
        check(HideRule.withTag("a #pin").equals("a #pin #mixhide"), "keeps other tags");
        check(HideRule.withTag("#mixhide").equals("#mixhide"), "only once");
        check(HideRule.withoutTag("a #pin #mixhide").equals("a #pin"), "remove at end");
        check(HideRule.withoutTag("#mixhide a").equals("a"), "remove at start");

        check(HideRule.keepTag("old", "new #mixhide").equals("old #mixhide"), "undo keeps hidden");
        check(HideRule.keepTag("old #mixhide", "new").equals("old"), "undo keeps shown");
        check(HideRule.keepTag("a #mixhide b", "#mixhide").equals("a #mixhide b"), "undo leaves text alone");
        check(HideRule.keepTag("", "x").equals(""), "untagged");

        Set<String> hidden = Set.of("c", "d");
        List<String> all = List.of("a", "b", "c", "d");
        click(List.of("a", "c"), all, hidden, true, List.of("a"));
        click(List.of("c"), all, hidden, false, List.of("c"));
        click(List.of(), all, hidden, false, List.of("c", "d"));
        System.out.println("HideRuleTest OK (" + checks + " checks)");
    }

    private static void click(List<String> selected, List<String> all, Set<String> hidden, boolean hide, List<String> tracks) {
        HideRule.Click<String> c = HideRule.click(selected, all, hidden::contains);
        check(c.hide() == hide && c.tracks().equals(tracks), "click " + selected + " -> " + c);
    }

    private static void check(boolean ok, String what) {
        checks++;
        if (!ok) {
            throw new AssertionError(what);
        }
    }
}
