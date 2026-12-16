package io.github.blaublue1303.airshiptimetable.timetable;

import java.util.UUID;

/**
 * Predicted arrival of a ship at a station.
 *
 * @param etaTicks  ticks from now, 0 = the ship is there, {@link Leg#UNKNOWN} = not predictable
 * @param earliest  true when an unpredictable stay comes before this stop, so the time is only the earliest possible one
 * @param nextStationName where the ship flies after this stop ("" if the schedule ends here)
 */
public record Arrival(UUID stationId, String stationName, long etaTicks, boolean earliest, String nextStationName) {
    public boolean predictable() {
        return etaTicks >= 0;
    }
}
