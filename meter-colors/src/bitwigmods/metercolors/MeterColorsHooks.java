package bitwigmods.metercolors;

import bitwig.obf.SZB; // a colour
import bitwig.obf.aFL; // one channel of a level meter
import bml.api.At;
import bml.api.Hook;
import com.bitwig.graphics.ofb; // a colour gradient

/**
 * Mixer: Meter Colors.
 *
 * aFL.beI(meter, gradient, muted, clipping) builds the meter's gradient from the top (0.0) to the bottom (1.0),
 * anew at each repaint. Calls 7-15 of ofb.beI in it are the stops of the meter that is neither muted nor clipping;
 * each is replaced by this mod's position and colour (MeterState). Names are Bitwig 6.1.7 (macOS).
 */
public final class MeterColorsHooks {
    private static volatile boolean loggedProblem = false;

    private MeterColorsHooks() {
    }

    private static void stop(int index, ofb gradient, double position, SZB colour) {
        double ownPosition;
        SZB ownColour;
        try {
            MeterState.Look look = MeterState.look();
            int rgb = look.rgb()[MeterModel.zone(index)];
            ownPosition = look.positions()[index];
            ownColour = new SZB((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f);
        } catch (Throwable problem) {
            if (!loggedProblem) {
                loggedProblem = true;
                MeterState.MOD.log("meter colours failed, the meter looks as before", problem);
            }
            ownPosition = position;
            ownColour = colour;
        }
        gradient.beI(ownPosition, ownColour);
    }

    @Hook(id = "stop-1", target = aFL.class, method = "beI(LaFL;Lcom/bitwig/graphics/ofb;ZZ)V",
            at = At.REPLACE_CALL, callOwner = ofb.class, call = "beI(DLSZB;)V", occurrence = 7)
    public static void stop1(ofb gradient, double position, SZB colour) {
        stop(0, gradient, position, colour);
    }

    @Hook(id = "stop-2", target = aFL.class, method = "beI(LaFL;Lcom/bitwig/graphics/ofb;ZZ)V",
            at = At.REPLACE_CALL, callOwner = ofb.class, call = "beI(DLSZB;)V", occurrence = 8)
    public static void stop2(ofb gradient, double position, SZB colour) {
        stop(1, gradient, position, colour);
    }

    @Hook(id = "stop-3", target = aFL.class, method = "beI(LaFL;Lcom/bitwig/graphics/ofb;ZZ)V",
            at = At.REPLACE_CALL, callOwner = ofb.class, call = "beI(DLSZB;)V", occurrence = 9)
    public static void stop3(ofb gradient, double position, SZB colour) {
        stop(2, gradient, position, colour);
    }

    @Hook(id = "stop-4", target = aFL.class, method = "beI(LaFL;Lcom/bitwig/graphics/ofb;ZZ)V",
            at = At.REPLACE_CALL, callOwner = ofb.class, call = "beI(DLSZB;)V", occurrence = 10)
    public static void stop4(ofb gradient, double position, SZB colour) {
        stop(3, gradient, position, colour);
    }

    @Hook(id = "stop-5", target = aFL.class, method = "beI(LaFL;Lcom/bitwig/graphics/ofb;ZZ)V",
            at = At.REPLACE_CALL, callOwner = ofb.class, call = "beI(DLSZB;)V", occurrence = 11)
    public static void stop5(ofb gradient, double position, SZB colour) {
        stop(4, gradient, position, colour);
    }

    @Hook(id = "stop-6", target = aFL.class, method = "beI(LaFL;Lcom/bitwig/graphics/ofb;ZZ)V",
            at = At.REPLACE_CALL, callOwner = ofb.class, call = "beI(DLSZB;)V", occurrence = 12)
    public static void stop6(ofb gradient, double position, SZB colour) {
        stop(5, gradient, position, colour);
    }

    @Hook(id = "stop-7", target = aFL.class, method = "beI(LaFL;Lcom/bitwig/graphics/ofb;ZZ)V",
            at = At.REPLACE_CALL, callOwner = ofb.class, call = "beI(DLSZB;)V", occurrence = 13)
    public static void stop7(ofb gradient, double position, SZB colour) {
        stop(6, gradient, position, colour);
    }

    @Hook(id = "stop-8", target = aFL.class, method = "beI(LaFL;Lcom/bitwig/graphics/ofb;ZZ)V",
            at = At.REPLACE_CALL, callOwner = ofb.class, call = "beI(DLSZB;)V", occurrence = 14)
    public static void stop8(ofb gradient, double position, SZB colour) {
        stop(7, gradient, position, colour);
    }

    @Hook(id = "stop-9", target = aFL.class, method = "beI(LaFL;Lcom/bitwig/graphics/ofb;ZZ)V",
            at = At.REPLACE_CALL, callOwner = ofb.class, call = "beI(DLSZB;)V", occurrence = 15)
    public static void stop9(ofb gradient, double position, SZB colour) {
        stop(8, gradient, position, colour);
    }
}
