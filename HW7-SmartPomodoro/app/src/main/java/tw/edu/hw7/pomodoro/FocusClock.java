package tw.edu.hw7.pomodoro;

import java.util.Locale;

// Use a monotonic deadline so a delayed tick or a sleep does not stretch the session.
final class FocusClock {
    static final int STANDARD_SECONDS = 25 * 60;
    static final int DEMO_SECONDS = 15;

    static int remaining(long deadlineMs, long nowMs) {
        long delta = Math.max(0, deadlineMs - nowMs);
        return (int) ((delta + 999) / 1000);
    }

    static String display(int seconds) {
        return String.format(Locale.US, "%02d:%02d", seconds / 60, seconds % 60);
    }

    static String hint(int seconds) {
        return seconds >= 60 ? "約 " + ((seconds + 59) / 60) + " 分鐘" : seconds + " 秒";
    }
}
