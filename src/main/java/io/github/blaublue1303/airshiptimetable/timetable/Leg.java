package io.github.blaublue1303.airshiptimetable.timetable;

import java.util.UUID;

/**
 * One entry of an airship schedule: fly to {@code stationName}, then wait there.
 *
 * @param travelTicks recorded flight time to the station, or {@link #UNKNOWN}
 * @param waitTicks   expected stay at the station, or {@link #UNKNOWN} (cargo, redstone and similar conditions)
 */
public record Leg(UUID stationId, String stationName, long travelTicks, long waitTicks) {
    public static final long UNKNOWN = -1L;

    public boolean travelKnown() {
        return travelTicks >= 0;
    }

    public boolean waitKnown() {
        return waitTicks >= 0;
    }
}
