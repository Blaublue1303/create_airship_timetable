package io.github.blaublue1303.airshiptimetable.timetable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class AirConnectionsTest {
    private static Leg leg(String name, long travel, long wait) {
        return new Leg(UUID.nameUUIDFromBytes(name.getBytes()), name, travel, wait);
    }

    private static ShipTimetable ship(String name, List<Leg> legs, int index, boolean loop) {
        ShipRun run = EtaCalculator.run(legs, index, 0, true, 0, loop);
        return new ShipTimetable(UUID.nameUUIDFromBytes(name.getBytes()), name, "", "minecraft:overworld",
                List.of(), run);
    }

    // A -> B -> C -> A, waiting at A now. Times: A 0-200, B 1200-1300, C 1900-1900, A 2900-3100 ...
    private final List<Leg> round = List.of(leg("A", 1000, 200), leg("B", 1000, 100), leg("C", 600, 0));

    @Test
    void directRide() {
        List<AirConnections.Ride> rides = AirConnections.rides(List.of(ship("Z", round, 0, true)),
                "A"::equals, "C"::equals, 0);
        assertEquals(1, rides.size());
        assertEquals(200, rides.get(0).departure());
        assertEquals(1900, rides.get(0).arrival());
        assertEquals(3, rides.get(0).calls().size());
    }

    @Test
    void laterRoundWhenTooLate() {
        // the ship left A at 200; next departure from A is one period later
        List<AirConnections.Ride> rides = AirConnections.rides(List.of(ship("Z", round, 0, true)),
                "A"::equals, "B"::equals, 500);
        assertEquals(1, rides.size());
        assertEquals(200 + 2900, rides.get(0).departure());
    }

    @Test
    void rideAcrossScheduleEnd() {
        List<AirConnections.Ride> rides = AirConnections.rides(List.of(ship("Z", round, 0, true)),
                "C"::equals, "B"::equals, 0);
        assertEquals(1, rides.size());
        assertEquals(1900, rides.get(0).departure());
        assertEquals(2900 + 200 + 1000, rides.get(0).arrival());
    }

    @Test
    void noRideWithoutLoopWhenTooLate() {
        assertTrue(AirConnections.rides(List.of(ship("Z", round, 0, false)), "A"::equals, "B"::equals, 500).isEmpty());
    }

    @Test
    void fasterShipFirst() {
        List<Leg> fast = List.of(leg("A", 100, 50), leg("C", 300, 0));
        List<AirConnections.Ride> rides = AirConnections.rides(
                List.of(ship("Slow", round, 0, true), ship("Fast", fast, 0, true)), "A"::equals, "C"::equals, 0);
        assertEquals("Fast", rides.get(0).ship().shipName());
        assertEquals(350, rides.get(0).arrival());
    }
}
