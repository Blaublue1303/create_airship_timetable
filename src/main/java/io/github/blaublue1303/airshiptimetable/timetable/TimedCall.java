package io.github.blaublue1303.airshiptimetable.timetable;

import java.util.UUID;

/**
 * A stop of a ship with fixed times, used for route planning.
 *
 * @param entryIndex     schedule entry this stop belongs to
 * @param arrivalTicks   ticks from now until the ship is at the station (0 = it is there)
 * @param departureTicks ticks from now until it leaves again
 * @param lap            0 for the current round of the schedule, 1 for the next one
 */
public record TimedCall(UUID stationId, String stationName, int entryIndex, long arrivalTicks, long departureTicks,
                        int lap) {
}
