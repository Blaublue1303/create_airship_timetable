package io.github.blaublue1303.airshiptimetable.timetable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class MenuTest {
    private static final UUID ONE = UUID.nameUUIDFromBytes("1".getBytes());
    private static final UUID TWO = UUID.nameUUIDFromBytes("2".getBytes());

    private static final ShipTimetable BETA = new ShipTimetable(TWO, "Beta", "", "minecraft:overworld",
            List.of(new Arrival(ONE, "Hafen", 100, false, "Berg")));
    private static final ShipTimetable ALPHA = new ShipTimetable(ONE, "alpha", "", "minecraft:overworld",
            List.of(new Arrival(TWO, "Berg", 900, false, "Hafen"), new Arrival(ONE, "Hafen", 2000, false, "Berg")));
    private static final Menu.Data DATA = new Menu.Data(List.of(BETA, ALPHA),
            Menu.stationList(List.of(BETA, ALPHA), List.of("Wald"), "Wald"), List.of("Ha*"), "Wald");

    @Test
    void shipsAreSortedAndOpenIntoTheirStops() {
        List<Menu.Row> closed = Menu.shipRows(DATA, Set.of(), "");
        assertEquals(List.of("alpha", "Beta"), closed.stream().map(Menu.Row::title).toList());
        assertEquals("Berg", closed.get(0).detail());
        List<Menu.Row> open = Menu.shipRows(DATA, Set.of(ONE.toString()), "");
        assertEquals(List.of("alpha", "Berg", "Hafen", "Beta"), open.stream().map(Menu.Row::title).toList());
        assertNull(open.get(0).arrival());
    }

    @Test
    void searchFindsShipsAndTheirStations() {
        assertEquals(1, Menu.shipRows(DATA, Set.of(), "bet").size());
        assertEquals(1, Menu.shipRows(DATA, Set.of(), "berg").size());
        assertEquals(List.of("Berg"), Menu.stationRows(DATA, Set.of(), "er").stream().map(Menu.Row::title).toList());
    }

    @Test
    void nearestStationComesFirstAndWatchedOnesRing() {
        List<Menu.Row> rows = Menu.stationRows(DATA, Set.of("Hafen"), "");
        assertEquals(List.of("Wald", "Berg", "Hafen", "Beta", "alpha"), rows.stream().map(Menu.Row::title).toList());
        assertTrue(rows.get(0).marked());
        assertNull(rows.get(0).arrival());
        assertTrue(rows.get(2).watched());
    }
}
