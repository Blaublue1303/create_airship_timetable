package io.github.blaublue1303.airshiptimetable.timetable;

import java.util.List;
import java.util.UUID;

/**
 * Snapshot of one automated ship and its upcoming stops.
 *
 * @param dimension dimension id such as {@code minecraft:overworld} (plain text, so the class needs no Minecraft code)
 * @param run       stops with exact times, for the Railways Navigator route search
 */
public record ShipTimetable(UUID transponderId, String shipName, String scheduleTitle, String dimension,
                            List<Arrival> arrivals, ShipRun run) {

    public ShipTimetable(UUID transponderId, String shipName, String scheduleTitle, String dimension,
                         List<Arrival> arrivals) {
        this(transponderId, shipName, scheduleTitle, dimension, arrivals, ShipRun.EMPTY);
    }
}
