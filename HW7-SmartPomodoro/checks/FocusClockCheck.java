package tw.edu.hw7.pomodoro;

public final class FocusClockCheck {
    public static void main(String[] args) {
        check(FocusClock.display(FocusClock.STANDARD_SECONDS).equals("25:00"), "25 minute default");
        check(FocusClock.display(FocusClock.DEMO_SECONDS).equals("00:15"), "15 second demo");
        check(FocusClock.remaining(25000, 0) == 25, "initial deadline");
        check(FocusClock.remaining(25000, 1010) == 24, "jitter does not skip a second");
        check(FocusClock.remaining(25000, 24999) == 1, "round up before zero");
        check(FocusClock.remaining(25000, 25000) == 0, "finish exactly at deadline");
        check(FocusClock.remaining(25000, 92500) == 0, "large gap never produces negatives");
        check(FocusClock.display(0).equals("00:00"), "finished formatting");
        System.out.println("8 FocusClock checks passed.");
    }

    private static void check(boolean value, String name) {
        if (!value) throw new AssertionError(name);
    }
}
