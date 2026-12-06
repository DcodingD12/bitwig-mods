package bitwigmods.newtrackoutput;

public final class OutputRuleTest {
    public static void main(String[] args) {
        check(OutputRule.isTarget("#newtracks"), "tag");
        check(OutputRule.isTarget("drum bus #NewTracks, keep"), "tag inside text, any case");
        check(!OutputRule.isTarget(null) && !OutputRule.isTarget("") && !OutputRule.isTarget("newtracks"), "no tag");
        check(!OutputRule.isTarget("#newtracksx") && !OutputRule.isTarget("##newtracks"), "only the whole word");

        check(OutputRule.withTag(null).equals("#newtracks"), "tag on an empty comment");
        check(OutputRule.withTag("mix").equals("mix #newtracks"), "tag appended");
        check(OutputRule.withTag("mix #newtracks").equals("mix #newtracks"), "tag only once");
        check(OutputRule.withoutTag("mix #newtracks").equals("mix"), "removed at the end");
        check(OutputRule.withoutTag("#newtracks mix").equals("mix"), "removed at the start");
        check(OutputRule.withoutTag("a #newtracks b").equals("a b"), "removed in the middle");
        check(OutputRule.withoutTag("#newtracks").isEmpty() && OutputRule.withoutTag(null).isEmpty(), "empty");

        check(OutputRule.redirect(true, true, true, false), "new top-level track with a target");
        check(!OutputRule.redirect(false, true, true, false), "copied, moved or loaded");
        check(!OutputRule.redirect(true, false, true, false), "inside a group");
        check(!OutputRule.redirect(true, true, false, false), "no target");
        check(!OutputRule.redirect(true, true, true, true), "the target itself");
        check(OutputRule.isPremaster("#premaster #newtracks"), "pre-master tag");
        check(!OutputRule.isPremaster(null) && !OutputRule.isPremaster("#premasters"), "no pre-master tag");
        check(OutputRule.withoutTag("#premaster #newtracks").equals("#premaster"), "target moved elsewhere");
        check(OutputRule.effectIndex(3, 2) == 2, "appended effect goes in front of the pre-master");
        check(OutputRule.effectIndex(1, 2) == 1, "earlier position stays");
        check(OutputRule.effectIndex(3, -1) == 3, "no pre-master");
        check(OutputRule.arrives(true, false, false), "made by the factory");
        check(OutputRule.arrives(false, false, true), "an import that goes to the master");
        check(!OutputRule.arrives(false, true, true), "a move");
        check(!OutputRule.arrives(false, false, false), "a copy with an output of its own");
        System.out.println("OUTPUT_RULE_OK");
    }

    private static void check(boolean ok, String what) {
        if (!ok) {
            throw new AssertionError(what);
        }
    }
}
