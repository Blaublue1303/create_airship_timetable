package io.github.blaublue1303.airshiptimetable.timetable;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Arrival times as chat text. */
public final class EtaText {
    private EtaText() {
    }

    /** "now", "in 2:30", "in about 2:30", "at the earliest in 2:30" or "unknown". */
    public static MutableComponent of(Arrival arrival) {
        if (!arrival.predictable()) {
            return Component.translatable("airshiptimetable.eta.unknown");
        }
        if (arrival.etaTicks() < 200) {
            return Component.translatable("airshiptimetable.eta.now");
        }
        String time = TimeFormat.clock(arrival.etaTicks());
        return Component.translatable(arrival.earliest() ? "airshiptimetable.eta.earliest"
                : arrival.approximate() ? "airshiptimetable.eta.about" : "airshiptimetable.eta.in", time);
    }

}
