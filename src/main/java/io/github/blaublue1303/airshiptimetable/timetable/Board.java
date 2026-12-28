package io.github.blaublue1303.airshiptimetable.timetable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Departure board rows from ship timetables. Pure Java, unit tested. */
public final class Board {
    private Board() {
    }

    /** {@code dimension} null = all dimensions. */
    public static List<BoardEntry> build(List<ShipTimetable> ships, String dimension, StationFilter filter, int maxRows) {
        List<BoardEntry> entries = new ArrayList<>();
        for (ShipTimetable ship : ships) {
            if (dimension != null && !ship.dimension().equals(dimension)) {
                continue;
            }
            for (Arrival arrival : ship.arrivals()) {
                if (filter.matches(arrival.stationName())) {
                    entries.add(new BoardEntry(ship.shipName(), ship.scheduleTitle(), arrival, ship.transponderId()));
                    break;
                }
            }
        }
        entries.sort(Comparator.comparingLong((BoardEntry e) -> e.arrival().predictable() ? e.arrival().etaTicks() : Long.MAX_VALUE)
                .thenComparing(BoardEntry::shipName, String.CASE_INSENSITIVE_ORDER));
        return entries.size() > maxRows ? List.copyOf(entries.subList(0, maxRows)) : entries;
    }
}
