package bitwigmods.browserpreviewvolume;

public final class CcRuleTest {
    private static void check(boolean ok, String what) {
        if (!ok) {
            throw new AssertionError(what);
        }
    }

    public static void main(String[] args) {
        check(CcRule.key(0xB0, 7) == 7, "CC 7, channel 1");
        check(CcRule.key(0xB2, 7) == 263, "CC 7, channel 3");
        check(CcRule.key(0x90, 7) == CcRule.NONE, "note on is ignored");
        check(CcRule.key(0xE0, 7) == CcRule.NONE, "pitch bend is ignored");
        check(CcRule.key(0xB0, 123) == CcRule.NONE, "channel mode messages are ignored");
        check(CcRule.position(0) == 0.0, "bottom");
        check(CcRule.position(127) == 1.0, "top");
        check(CcRule.position(200) == 1.0 && CcRule.position(-1) == 0.0, "clamped");
        check(CcRule.describe(263).equals("CC 7 on channel 3"), "text");
        check(CcRule.label(77).equals("CC77 (Ch. 1)"), "menu row");
        check(CcRule.label(263).equals("CC7 (Ch. 3)"), "menu row, channel 3");
        System.out.println("CcRuleTest OK");
    }
}
