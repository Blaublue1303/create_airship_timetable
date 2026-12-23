package io.github.blaublue1303.airshiptimetable.timetable;

import java.util.UUID;

/**
 * One entry of an airship schedule: fly to {@code stationName}, then wait there.
 *
 * @param travelTicks recorded flight time to the station, or {@link #UNKNOWN}
 * @param waitTicks   expected stay at the station, or {@link #UNKNOWN} (cargo, redstone and similar conditions)
 * @param estimateTicks typical stay seen earlier at a stop whose stay can't be predicted, or {@link #UNKNOWN}
 */
public record Leg(UUID stationId, String stationName, long travelTicks, long waitTicks, long estimateTicks) {
    public static final long UNKNOWN = -1L;

    public Leg(UUID stationId, String stationName, long travelTicks, long waitTicks) {
        this(stationId, stationName, travelTicks, waitTicks, UNKNOWN);
    }

    public boolean travelKnown() {
        return travelTicks >= 0;
    }

    public boolean waitKnown() {
        return waitTicks >= 0;
    }
}
