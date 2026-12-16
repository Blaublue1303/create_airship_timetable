package io.github.blaublue1303.airshiptimetable.timetable;

import java.util.List;
import java.util.UUID;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Snapshot of one automated ship and its upcoming stops. */
public record ShipTimetable(UUID transponderId, String shipName, String scheduleTitle, ResourceKey<Level> dimension,
                            List<Arrival> arrivals) {
}
