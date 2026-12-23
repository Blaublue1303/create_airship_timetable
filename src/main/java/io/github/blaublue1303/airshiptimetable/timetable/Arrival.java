package io.github.blaublue1303.airshiptimetable.timetable;

import java.util.UUID;

/**
 * Predicted arrival of a ship at a station.
 *
 * @param etaTicks  ticks from now, 0 = the ship is there, {@link Leg#UNKNOWN} = not predictable
 * @param earliest  true when an unpredictable stay comes before this stop, so the time is only the earliest possible one
 * @param nextStationName where the ship flies after this stop ("" if the schedule ends here)
 * @param approximate true when the time contains a stay length learned from earlier visits
 */
public record Arrival(UUID stationId, String stationName, long etaTicks, boolean earliest, String nextStationName,
                      boolean approximate) {
    public Arrival(UUID stationId, String stationName, long etaTicks, boolean earliest, String nextStationName) {
        this(stationId, stationName, etaTicks, earliest, nextStationName, false);
    }

    /** The same arrival {@code ticks} later. */
    public Arrival aged(long ticks) {
        return predictable()
                ? new Arrival(stationId, stationName, Math.max(0, etaTicks - ticks), earliest, nextStationName, approximate)
                : this;
    }

    public boolean predictable() {
        return etaTicks >= 0;
    }
}
