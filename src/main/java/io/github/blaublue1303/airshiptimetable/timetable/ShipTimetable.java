package io.github.blaublue1303.airshiptimetable.timetable;

import java.util.List;
import java.util.UUID;

/**
 * Snapshot of one automated ship and its upcoming stops.
 *
 * @param dimension dimension id such as {@code minecraft:overworld} (plain text, so the class needs no Minecraft code)
 * @param run       stops with exact times, for the Railways Navigator route search
 * @param paused    the ship is paused, its times are only the earliest possible ones
 */
public record ShipTimetable(UUID transponderId, String shipName, String scheduleTitle, String dimension,
                            List<Arrival> arrivals, ShipRun run, boolean paused) {

    public ShipTimetable(UUID transponderId, String shipName, String scheduleTitle, String dimension,
                         List<Arrival> arrivals, ShipRun run) {
        this(transponderId, shipName, scheduleTitle, dimension, arrivals, run, false);
    }

    public ShipTimetable(UUID transponderId, String shipName, String scheduleTitle, String dimension,
                         List<Arrival> arrivals) {
        this(transponderId, shipName, scheduleTitle, dimension, arrivals, ShipRun.EMPTY, false);
    }

    /** A paused ship: no time is certain any more and it is left out of the route search. */
    public ShipTimetable asPaused() {
        List<Arrival> late = arrivals.stream()
                .map(a -> a.predictable()
                        ? new Arrival(a.stationId(), a.stationName(), a.etaTicks(), true, a.nextStationName())
                        : a)
                .toList();
        return new ShipTimetable(transponderId, shipName, scheduleTitle, dimension, late, ShipRun.EMPTY, true);
    }

    /** The same snapshot {@code ticks} later, for reading it between two refreshes. */
    public ShipTimetable aged(long ticks) {
        if (ticks <= 0 || paused) {
            return this;
        }
        return new ShipTimetable(transponderId, shipName, scheduleTitle, dimension,
                arrivals.stream().map(a -> a.aged(ticks)).toList(), run.aged(ticks), false);
    }
}
