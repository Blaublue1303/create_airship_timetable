package io.github.blaublue1303.airshiptimetable.timetable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class ShipRunTest {
    private static Leg leg(String name, long travel, long wait) {
        return new Leg(UUID.nameUUIDFromBytes(name.getBytes()), name, travel, wait);
    }

    private final List<Leg> round = List.of(
            leg("A", 1000, 200),
            leg("B", 2400, 100),
            leg("C", 600, 0));

    @Test
    void loopingScheduleCoversTwoRounds() {
        ShipRun run = EtaCalculator.run(round, 1, 400, false, 0, true);
        assertEquals(6, run.calls().size());
        assertEquals(3, run.boardable());
        assertEquals(1000 + 200 + 2400 + 100 + 600, run.period());

        TimedCall b = run.calls().get(0);
        assertEquals("B", b.stationName());
        assertEquals(2000, b.arrivalTicks());
        assertEquals(2100, b.departureTicks());
        assertEquals(0, b.lap());

        TimedCall a = run.calls().get(2);
        assertEquals("A", a.stationName());
        assertEquals(2100 + 600 + 0 + 1000, a.arrivalTicks());
        assertEquals(1, a.lap()); // A starts the next round of the schedule
        assertEquals(run.period(), run.calls().get(3).arrivalTicks() - b.arrivalTicks());
    }

    @Test
    void waitingShipCountsRemainingStay() {
        ShipRun run = EtaCalculator.run(round, 0, 0, true, 50, true);
        assertEquals(0, run.calls().get(0).arrivalTicks());
        assertEquals(150, run.calls().get(0).departureTicks());
        assertEquals(150 + 2400, run.calls().get(1).arrivalTicks());
    }

    @Test
    void stopsAtUnknownStay() {
        List<Leg> legs = List.of(leg("A", 1000, 200), leg("B", 500, Leg.UNKNOWN), leg("C", 300, 0));
        ShipRun run = EtaCalculator.run(legs, 0, 0, false, 0, true);
        assertEquals(2, run.calls().size());
        TimedCall b = run.calls().get(1);
        assertEquals("B", b.stationName());
        assertEquals(b.arrivalTicks(), b.departureTicks()); // only for getting off
        assertEquals(1, run.boardable());
        assertEquals(0, run.period());
        assertTrue(run.usable());
    }

    @Test
    void nonLoopingScheduleEndsAtLastStop() {
        ShipRun run = EtaCalculator.run(round, 1, 0, false, 0, false);
        assertEquals(2, run.calls().size());
        assertEquals("C", run.calls().get(1).stationName());
        assertEquals(1, run.boardable());
        assertEquals(0, run.period());
    }

    @Test
    void unknownFlightGivesNothing() {
        List<Leg> legs = List.of(leg("A", Leg.UNKNOWN, 200), leg("B", 500, 0));
        assertFalse(EtaCalculator.run(legs, 0, 0, false, 0, true).usable());
    }
}
