package bitwigmods.browserpreviewvolume;

/** Which MIDI message is meant, and which volume it stands for. Plain Java (tested without Bitwig). */
public final class CcRule {
    /** Nothing learned yet. */
    public static final int NONE = -1;

    private CcRule() {
    }

    /**
     * One number for "controller number on a channel" (0 .. 2047), or NONE if the message is not a usable
     * control change. CC 120-127 are channel mode messages (all notes off and so on), never a knob.
     */
    public static int key(int status, int data1) {
        if ((status & 0xF0) != 0xB0 || data1 < 0 || data1 > 119) {
            return NONE;
        }
        return (status & 0x0F) * 128 + data1;
    }

    /** The slider position 0..1 for a CC value 0..127 (absolute: 0 = bottom, 127 = top). */
    public static double position(int data2) {
        return Math.max(0, Math.min(127, data2)) / 127.0;
    }

    /** "CC7 (Ch. 1)", written like Bitwig's own mapping rows. */
    public static String label(int key) {
        return "CC" + (key % 128) + " (Ch. " + (key / 128 + 1) + ")";
    }

    /** "CC 7 on channel 1", for the log. */
    public static String describe(int key) {
        return "CC " + (key % 128) + " on channel " + (key / 128 + 1);
    }
}
