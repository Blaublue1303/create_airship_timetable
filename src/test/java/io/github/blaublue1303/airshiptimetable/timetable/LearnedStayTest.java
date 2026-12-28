package io.github.blaublue1303.airshiptimetable.timetable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class LearnedStayTest {
    private static final UUID A = UUID.nameUUIDFromBytes("a".getBytes());
    private static final UUID B = UUID.nameUUIDFromBytes("b".getBytes());

    @Test
    void estimateIsTheMedianOfTheLastVisits() {
        StayMemory memory = new StayMemory();
        assertEquals(Leg.UNKNOWN, memory.estimate("x"));
        for (long ticks : new long[]{9000, 100, 200, 300, 400, 5000}) {
            memory.record("x", ticks);
        }
        assertEquals(300, memory.estimate("x")); // 9000 is forgotten, 5000 is an outlier
    }

    @Test
    void estimatedStayMakesTheTimeApproximate() {
        List<Leg> legs = List.of(new Leg(A, "A", 100, Leg.UNKNOWN, 400), new Leg(B, "B", 600, 0));
        List<Arrival> arrivals = EtaCalculator.arrivals(legs, 0, 0, true, 100, true);
        assertEquals(900, arrivals.get(1).etaTicks());
        assertTrue(arrivals.get(1).approximate());
        assertFalse(arrivals.get(1).earliest());
    }

    @Test
    void overdueStayIsOnlyTheEarliestTime() {
        List<Leg> legs = List.of(new Leg(A, "A", 100, Leg.UNKNOWN, 400), new Leg(B, "B", 600, 0));
        Arrival next = EtaCalculator.arrivals(legs, 0, 0, true, 500, true).get(1);
        assertEquals(600, next.etaTicks());
        assertTrue(next.earliest());
        assertFalse(next.approximate());
    }

    @Test
    void pausedShipsAreNotExactAndNotRoutable() {
        List<Leg> legs = List.of(new Leg(A, "A", 100, 100), new Leg(B, "B", 600, 100));
        ShipTimetable ship = new ShipTimetable(A, "S", "", "minecraft:overworld",
                EtaCalculator.arrivals(legs, 0, 0, false, 0, true), EtaCalculator.run(legs, 0, 0, false, 0, true));
        assertTrue(ship.asPaused().arrivals().get(0).earliest());
        assertFalse(ship.asPaused().run().usable());
    }

    @Test
    void timesCountDownBetweenRefreshes() {
        List<Leg> legs = List.of(new Leg(A, "A", 100, 100), new Leg(B, "B", 600, 100));
        ShipTimetable ship = new ShipTimetable(A, "S", "", "minecraft:overworld",
                EtaCalculator.arrivals(legs, 0, 0, false, 0, true), EtaCalculator.run(legs, 0, 0, false, 0, true));
        assertEquals(60, ship.aged(40).arrivals().get(0).etaTicks());
        assertEquals(760, ship.aged(40).arrivals().get(1).etaTicks());
        assertEquals(60, ship.aged(40).run().calls().get(0).arrivalTicks());
        assertEquals(0, ship.aged(500).arrivals().get(0).etaTicks());
    }

    @Test
    void eachVisitIsAnnouncedOnce() {
        ArrivalWatch watch = new ArrivalWatch();
        assertTrue(watch.due(board(2000), 600).isEmpty());
        assertEquals(1, watch.due(board(600), 600).size());
        assertTrue(watch.due(board(580), 600).isEmpty());
        assertTrue(watch.due(board(700), 600).isEmpty()); // small jump back: same visit
        assertTrue(watch.due(board(590), 600).isEmpty());
        assertTrue(watch.due(board(3000), 600).isEmpty());
        assertEquals(1, watch.due(board(400), 600).size());
    }

    @Test
    void routeSearchUsesLearnedStaysOnlyIfAsked() {
        List<Leg> legs = List.of(new Leg(A, "A", 100, Leg.UNKNOWN, 400), new Leg(B, "B", 600, 100));
        assertFalse(EtaCalculator.run(legs, 0, 0, true, 0, true).usable());
        ShipRun run = EtaCalculator.run(legs, 0, 0, true, 0, true, true);
        assertTrue(run.usable());
        assertEquals(400, run.calls().get(0).departureTicks());
        assertEquals(1000, run.calls().get(1).arrivalTicks());
        assertEquals(1200, run.period());
        // Longer than usual already: nothing after this stop can be planned.
        assertFalse(EtaCalculator.run(legs, 0, 0, true, 500, true, true).usable());
    }

    @Test
    void shipsWithTheSameNameAreBothAnnounced() {
        Arrival here = new Arrival(A, "A", 100, false, "B");
        List<BoardEntry> both = List.of(new BoardEntry("S", "", here, A), new BoardEntry("S", "", here, B));
        assertEquals(2, new ArrivalWatch().due(both, 600).size());
        assertEquals(2, ArrivalWatch.merge(List.of(both, both)).size());
    }

    @Test
    void nearestStation() {
        List<Station> stations = List.of(new Station("far", 100, 64, 0), new Station("near", -5, 64, 0));
        assertEquals("near", Station.nearest(stations, 0, 64, 0).orElseThrow().name());
    }

    private static List<BoardEntry> board(long eta) {
        return List.of(new BoardEntry("S", "", new Arrival(A, "A", eta, false, "B")));
    }
}
