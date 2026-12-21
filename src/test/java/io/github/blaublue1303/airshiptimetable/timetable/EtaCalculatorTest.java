package io.github.blaublue1303.airshiptimetable.timetable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class EtaCalculatorTest {
    private static Leg leg(String name, long travel, long wait) {
        return new Leg(UUID.nameUUIDFromBytes(name.getBytes()), name, travel, wait);
    }

    private final List<Leg> round = List.of(
            leg("A", 1000, 200),
            leg("B", 2400, 100),
            leg("C", 600, 0));

    @Test
    void flyingToCurrentStation() {
        List<Arrival> arrivals = EtaCalculator.arrivals(round, 1, 400, false, 0, true);
        assertEquals(3, arrivals.size());
        assertEquals("B", arrivals.get(0).stationName());
        assertEquals(2000, arrivals.get(0).etaTicks());
        assertEquals("C", arrivals.get(0).nextStationName());
        // stay at B (100) + flight to C (600)
        assertEquals(2700, arrivals.get(1).etaTicks());
        // stay at C (0) + flight to A (1000), loops around
        assertEquals(3700, arrivals.get(2).etaTicks());
        assertEquals("A", arrivals.get(2).stationName());
        assertFalse(arrivals.get(2).earliest());
    }

    @Test
    void waitingAtStationCountsRemainingStay() {
        List<Arrival> arrivals = EtaCalculator.arrivals(round, 0, 0, true, 50, true);
        assertEquals(0, arrivals.get(0).etaTicks());
        // 150 left of the stay at A + 2400 flight to B
        assertEquals(2550, arrivals.get(1).etaTicks());
    }

    @Test
    void progressBeyondRecordingMeansArrivingNow() {
        assertEquals(0, EtaCalculator.arrivals(round, 2, 5000, false, 0, true).get(0).etaTicks());
    }

    @Test
    void unknownStayMakesLaterTimesEarliest() {
        List<Leg> legs = List.of(leg("A", 100, Leg.UNKNOWN), leg("B", 300, 0));
        List<Arrival> arrivals = EtaCalculator.arrivals(legs, 0, 0, false, 0, true);
        assertFalse(arrivals.get(0).earliest());
        assertEquals(400, arrivals.get(1).etaTicks());
        assertTrue(arrivals.get(1).earliest());
    }

    @Test
    void unknownFlightStopsPrediction() {
        List<Leg> legs = List.of(leg("A", 100, 0), leg("B", Leg.UNKNOWN, 0), leg("C", 100, 0));
        List<Arrival> arrivals = EtaCalculator.arrivals(legs, 0, 0, false, 0, true);
        assertTrue(arrivals.get(0).predictable());
        assertFalse(arrivals.get(1).predictable());
        assertFalse(arrivals.get(2).predictable());
    }

    @Test
    void scheduleWithoutLoopEnds() {
        List<Arrival> arrivals = EtaCalculator.arrivals(round, 1, 0, false, 0, false);
        assertEquals(2, arrivals.size());
        assertEquals("", arrivals.get(1).nextStationName());
    }

    @Test
    void badIndexGivesNothing() {
        assertTrue(EtaCalculator.arrivals(round, 7, 0, false, 0, true).isEmpty());
        assertTrue(EtaCalculator.arrivals(List.of(), 0, 0, false, 0, true).isEmpty());
    }

    @Test
    void waitTicksFromConditionGroups() {
        assertEquals(0, EtaCalculator.waitTicks(List.of()));
        // all conditions of a group must hold: the longest one counts
        assertEquals(300, EtaCalculator.waitTicks(List.of(List.of(100L, 300L))));
        // groups are alternatives: the quickest group counts
        assertEquals(100, EtaCalculator.waitTicks(List.of(List.of(400L), List.of(100L))));
        // an unpredictable alternative could finish first
        assertEquals(Leg.UNKNOWN, EtaCalculator.waitTicks(List.of(List.of(400L), List.of(Leg.UNKNOWN))));
    }

    @Test
    void nearestPoint() {
        double[][] points = {{0, 0, 0}, {10, 0, 0}, {20, 5, 0}};
        assertEquals(1, EtaCalculator.nearestPoint(points, 11, 1, 0));
        assertEquals(2, EtaCalculator.nearestPoint(points, 30, 5, 0));
        assertEquals(-1, EtaCalculator.nearestPoint(new double[0][], 0, 0, 0));
    }

    @Test
    void nearestPointFromOnlyGoesForward() {
        // route out and back along the same line: at x=10 on the way back the ship must not jump to the outward point
        double[][] points = {{0, 0, 0}, {10, 0, 0}, {20, 0, 0}, {10, 0, 0.1}, {0, 0, 0.1}};
        assertEquals(1, EtaCalculator.nearestPointFrom(points, 0, 10, 0, 0));
        assertEquals(3, EtaCalculator.nearestPointFrom(points, 2, 10, 0, 0));
        assertEquals(-1, EtaCalculator.nearestPointFrom(new double[0][], 0, 0, 0, 0));
    }

    @Test
    void clockFormat() {
        assertEquals("0:00", TimeFormat.clock(0));
        assertEquals("2:30", TimeFormat.clock(3000));
        assertEquals("1:00:05", TimeFormat.clock(72100));
    }
}
