package io.github.blaublue1303.airshiptimetable.timetable;

import java.util.List;

import io.github.blaublue1303.airshiptimetable.TimetableData;
import io.github.blaublue1303.airshiptimetable.aal.AalBridge;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;

/** Server-side timetable, refreshed once per second on the server thread. */
public final class TimetableCache {
    public static final int REFRESH_TICKS = 20;

    private static volatile List<ShipTimetable> ships = List.of();
    private static volatile boolean overridden;
    /** Server ticks since the last refresh. */
    private static volatile int age;

    private TimetableCache() {
    }

    public static void refresh(MinecraftServer server) {
        if (!overridden) {
            ships = List.copyOf(AalBridge.collect(server, TimetableData.get(server).stays()));
            TimetableData.get(server).setDirty();
            age = 0;
        }
    }

    public static void clear() {
        ships = List.of();
        overridden = false;
        age = 0;
        AalBridge.reset();
    }

    /** Called every server tick, so that times keep counting down between two refreshes. */
    public static void tick() {
        if (!overridden) {
            age++;
        }
    }

    /** Fixed ships instead of the real ones, for the self test. */
    public static void override(List<ShipTimetable> fixed) {
        ships = List.copyOf(fixed);
        overridden = true;
    }

    /** Names of all stations that appear in the timetable, for command suggestions. */
    public static java.util.SortedSet<String> stationNames() {
        java.util.SortedSet<String> names = new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (ShipTimetable ship : ships()) {
            for (Arrival arrival : ship.arrivals()) {
                if (!arrival.stationName().isBlank()) {
                    names.add(arrival.stationName());
                }
            }
        }
        return names;
    }

    public static List<ShipTimetable> ships() {
        int ticks = age;
        return ticks == 0 ? ships : ships.stream().map(ship -> ship.aged(ticks)).toList();
    }

    /** Next arrival of each ship at a station matching the filter, soonest first, unpredictable ones last. */
    public static List<BoardEntry> board(ResourceKey<Level> dimension, StationFilter filter, int maxRows) {
        return Board.build(ships(), dimension == null ? null : dimension.location().toString(), filter, maxRows);
    }

}
