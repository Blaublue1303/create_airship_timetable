package io.github.blaublue1303.airshiptimetable.timetable;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Arrival times as chat text. */
public final class EtaText {
    private EtaText() {
    }

    /** "now", "in 2:30", "at the earliest in 2:30" or "unknown". */
    public static MutableComponent of(Arrival arrival) {
        if (!arrival.predictable()) {
            return Component.translatable("airshiptimetable.eta.unknown");
        }
        if (arrival.etaTicks() < 200) {
            return Component.translatable("airshiptimetable.eta.now");
        }
        String time = clock(arrival.etaTicks());
        return Component.translatable(arrival.earliest() ? "airshiptimetable.eta.earliest" : "airshiptimetable.eta.in", time);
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
