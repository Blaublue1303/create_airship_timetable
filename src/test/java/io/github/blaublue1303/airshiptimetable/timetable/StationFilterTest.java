package io.github.blaublue1303.airshiptimetable.timetable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class StationFilterTest {
    @Test
    void wildcardsAndCase() {
        assertTrue(StationFilter.of("Hafen*").matches("hafen Nord"));
        assertTrue(StationFilter.of("*Nord").matches("Hafen Nord"));
        assertFalse(StationFilter.of("Hafen").matches("Hafen Nord"));
        assertTrue(StationFilter.of("").matches("anything"));
        assertTrue(StationFilter.of("a.b").matches("a.b"));
        assertFalse(StationFilter.of("a.b").matches("axb"));
    }

    @Test
    void boardListsNextArrivalPerShipSoonestFirst() {
        Arrival slowAtHafen = new Arrival(UUID.randomUUID(), "Hafen", 900, false, "Berg");
        Arrival fastAtHafen = new Arrival(UUID.randomUUID(), "Hafen", 100, false, "Dorf");
        Arrival unknown = new Arrival(UUID.randomUUID(), "Hafen", Leg.UNKNOWN, false, "");
        List<ShipTimetable> ships = List.of(
                new ShipTimetable(UUID.randomUUID(), "Zeppelin", "", null, List.of(slowAtHafen, fastAtHafen)),
                new ShipTimetable(UUID.randomUUID(), "Albatros", "", null, List.of(fastAtHafen)),
                new ShipTimetable(UUID.randomUUID(), "Geist", "", null, List.of(unknown)),
                new ShipTimetable(UUID.randomUUID(), "Möwe", "", null,
                        List.of(new Arrival(UUID.randomUUID(), "Berg", 10, false, ""))));
        List<BoardEntry> board = TimetableCache.board(ships, null, StationFilter.of("Hafen"), 10);
        assertEquals(3, board.size());
        assertEquals("Albatros", board.get(0).shipName());
        assertEquals("Zeppelin", board.get(1).shipName());
        assertEquals(900, board.get(1).arrival().etaTicks()); // first matching stop only
        assertEquals("Geist", board.get(2).shipName());
        assertEquals(1, TimetableCache.board(ships, null, StationFilter.of("Hafen"), 1).size());
    }
}
