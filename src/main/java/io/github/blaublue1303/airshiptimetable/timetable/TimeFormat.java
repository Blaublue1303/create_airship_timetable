package io.github.blaublue1303.airshiptimetable.timetable;

/** Time formatting without Minecraft classes. */
public final class TimeFormat {
    private TimeFormat() {
    }

    /** Ticks as m:ss, or h:mm:ss from one hour on. */
    public static String clock(long ticks) {
        long seconds = Math.max(0, ticks) / 20;
        long hours = seconds / 3600;
        long minutes = seconds / 60 % 60;
        long secs = seconds % 60;
        return hours > 0 ? String.format("%d:%02d:%02d", hours, minutes, secs) : String.format("%d:%02d", minutes, secs);
    }
}
