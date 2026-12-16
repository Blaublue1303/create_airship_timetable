package io.github.blaublue1303.airshiptimetable.timetable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import io.github.blaublue1303.airshiptimetable.aal.AalBridge;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;

/** Server-side timetable, refreshed once per second on the server thread. */
public final class TimetableCache {
    public static final int REFRESH_TICKS = 20;

    private static volatile List<ShipTimetable> ships = List.of();

    private TimetableCache() {
    }

    public static void refresh(MinecraftServer server) {
        ships = List.copyOf(AalBridge.collect(server));
    }

    public static void clear() {
        ships = List.of();
    }

    public static List<ShipTimetable> ships() {
        return ships;
    }

    /** Next arrival of each ship at a station matching the filter, soonest first, unpredictable ones last. */
    public static List<BoardEntry> board(ResourceKey<Level> dimension, StationFilter filter, int maxRows) {
        return board(ships, dimension, filter, maxRows);
    }

    static List<BoardEntry> board(List<ShipTimetable> ships, ResourceKey<Level> dimension, StationFilter filter, int maxRows) {
        List<BoardEntry> entries = new ArrayList<>();
        for (ShipTimetable ship : ships) {
            if (dimension != null && !ship.dimension().equals(dimension)) {
                continue;
            }
            for (Arrival arrival : ship.arrivals()) {
                if (filter.matches(arrival.stationName())) {
                    entries.add(new BoardEntry(ship.shipName(), ship.scheduleTitle(), arrival));
                    break;
                }
            }
        }
        entries.sort(Comparator.comparingLong((BoardEntry e) -> e.arrival().predictable() ? e.arrival().etaTicks() : Long.MAX_VALUE)
                .thenComparing(BoardEntry::shipName, String.CASE_INSENSITIVE_ORDER));
        return entries.size() > maxRows ? List.copyOf(entries.subList(0, maxRows)) : entries;
    }
}
