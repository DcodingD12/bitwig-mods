package bitwigmods.knobfinewheel;

public final class WheelStepTest {
    private static int checks = 0;

    public static void main(String[] args) {
        // Which wheel events the knob takes.
        check(WheelStep.takesWheel(true, false, false), "plain wheel");
        check(WheelStep.takesWheel(false, true, false), "Shift wheel arrives horizontally");
        check(WheelStep.takesWheel(true, true, false), "Shift vertical");
        check(!WheelStep.takesWheel(false, false, false), "plain sideways scroll stays");
        check(!WheelStep.takesWheel(true, false, true), "other modifier stays");
        check(!WheelStep.takesWheel(false, true, true), "Shift plus other modifier stays");
        // Size and direction: one notch up (-15 pixels) = +0.5 %, with Shift +0.1 %.
        near(WheelStep.change(-15, true, false), 0.005, "notch up");
        near(WheelStep.change(15, true, false), -0.005, "notch down");
        near(WheelStep.change(-15, true, true), 0.001, "fine notch up");
        near(WheelStep.change(-1, false, false), 0.005, "counted in notches");
        near(WheelStep.change(-3, true, false), 0.001, "small trackpad movement");
        near(WheelStep.change(0, true, false), 0.0, "no movement");
        // Whole-number knobs: one step per full notch, small movements add up.
        StepCounter steps = new StepCounter();
        check(steps.add(1.0) == 1, "one notch, one step");
        check(steps.add(0.4) == 0, "part of a notch waits");
        check(steps.add(0.4) == 0, "still waiting");
        check(steps.add(0.4) == 1, "adds up to a step");
        check(steps.add(-1.0) == -1, "turning back answers at once");
        check(steps.add(-2.5) == -2, "fast turn, several steps");
        near(WheelStep.notches(-30, true), 2.0, "two notches up");
        System.out.println("WheelStepTest OK (" + checks + " checks)");
    }

    private static void check(boolean ok, String what) {
        checks++;
        if (!ok) {
            throw new AssertionError(what);
        }
    }

    private static void near(double actual, double expected, String what) {
        check(Math.abs(actual - expected) < 1e-12, what + ": " + actual);
    }
}
