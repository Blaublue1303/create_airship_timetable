package io.github.blaublue1303.airshiptimetable.timetable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/** What the timetable menu shows. Pure Java, unit tested. */
public final class Menu {
    private Menu() {
    }

    /**
     * @param ships    all running ships
     * @param stations all station names, the nearest one first if {@code nearest} is not empty
     * @param watched  the station filters the player watches
     * @param nearest  name of the station closest to the player, or ""
     */
    public record Data(List<ShipTimetable> ships, List<String> stations, List<String> watched, String nearest) {
        public static final Data EMPTY = new Data(List.of(), List.of(), List.of(), "");
    }

    /**
     * One card of the menu.
     *
     * @param key      identifies the card across refreshes: ship id or station name (empty for child cards)
     * @param child    hangs below the card above it
     * @param title    ship or station name
     * @param detail   next station of a collapsed ship card, else empty
     * @param arrival  time shown at the right end, null for a station nothing flies to
     * @param watched  station card: the player gets arrival messages for it
     * @param marked   the nearest station, or a paused ship
     */
    public record Row(String key, boolean child, String title, String detail, Arrival arrival, boolean watched,
                      boolean marked) {
    }

    /** Ship cards sorted by name; an opened one is followed by its stops. */
    public static List<Row> shipRows(Data data, Set<String> open, String query) {
        List<Row> rows = new ArrayList<>();
        data.ships().stream()
                .filter(ship -> matches(query, ship.shipName())
                        || ship.arrivals().stream().anyMatch(a -> matches(query, a.stationName())))
                .sorted(Comparator.comparing(ShipTimetable::shipName, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(ShipTimetable::transponderId))
                .forEach(ship -> {
                    String key = ship.transponderId().toString();
                    boolean opened = open.contains(key);
                    Arrival next = ship.arrivals().isEmpty() ? null : ship.arrivals().get(0);
                    rows.add(new Row(key, false, ship.shipName(), opened || next == null ? "" : next.stationName(),
                            opened ? null : next, false, ship.paused()));
                    if (opened) {
                        for (Arrival arrival : ship.arrivals()) {
                            rows.add(new Row("", true, arrival.stationName(), "", arrival, false, false));
                        }
                    }
                });
        return rows;
    }

    /** Station cards in the given order (nearest first); an opened one is followed by the ships heading there. */
    public static List<Row> stationRows(Data data, Set<String> open, String query) {
        List<Row> rows = new ArrayList<>();
        for (String station : data.stations()) {
            if (!matches(query, station)) {
                continue;
            }
            List<BoardEntry> board = Board.build(data.ships(), null, StationFilter.of(station), Integer.MAX_VALUE);
            boolean opened = open.contains(station);
            rows.add(new Row(station, false, station, "", opened || board.isEmpty() ? null : board.get(0).arrival(),
                    isWatched(data.watched(), station), station.equals(data.nearest())));
            if (opened) {
                for (BoardEntry entry : board) {
                    rows.add(new Row("", true, entry.shipName(), "", entry.arrival(), false, false));
                }
            }
        }
        return rows;
    }

    /** All station names, sorted, with the nearest one moved to the front. */
    public static List<String> stationList(List<ShipTimetable> ships, List<String> known, String nearest) {
        Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        names.addAll(known);
        ships.forEach(ship -> ship.arrivals().forEach(a -> names.add(a.stationName())));
        names.removeIf(String::isBlank);
        List<String> list = new ArrayList<>(names);
        if (list.remove(nearest)) {
            list.add(0, nearest);
        }
        return list;
    }

    public static boolean isWatched(List<String> watched, String station) {
        return watched.stream().anyMatch(filter -> StationFilter.of(filter).matches(station));
    }

    private static boolean matches(String query, String text) {
        return query.isBlank() || text.toLowerCase(Locale.ROOT).contains(query.trim().toLowerCase(Locale.ROOT));
    }
}
