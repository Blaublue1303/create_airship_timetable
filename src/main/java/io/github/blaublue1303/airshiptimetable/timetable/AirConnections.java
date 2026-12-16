package io.github.blaublue1303.airshiptimetable.timetable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Finds airship rides between two stations, for route search in Railways Navigator versions without a timetable index.
 * Pure Java, unit tested. All times are ticks from now.
 */
public final class AirConnections {
    private AirConnections() {
    }

    /**
     * One ride: board {@code ship} at call {@code board} and leave it at call {@code alight}.
     *
     * @param shift added to the times of the calls, a multiple of the ship's period (later rounds of the schedule)
     */
    public record Ride(ShipTimetable ship, int board, int alight, long shift) {
        public TimedCall from() {
            return ship.run().calls().get(board);
        }

        public TimedCall to() {
            return ship.run().calls().get(alight);
        }

        public long departure() {
            return from().departureTicks() + shift;
        }

        public long arrival() {
            return to().arrivalTicks() + shift;
        }

        public List<TimedCall> calls() {
            return ship.run().calls().subList(board, alight + 1);
        }
    }

    /**
     * The best ride of every ship from a station matching {@code from} to one matching {@code to}, leaving at
     * {@code notBefore} or later; soonest arrival first.
     */
    public static List<Ride> rides(List<ShipTimetable> ships, Predicate<String> from, Predicate<String> to,
                                   long notBefore) {
        List<Ride> result = new ArrayList<>();
        for (ShipTimetable ship : ships) {
            Ride best = bestRide(ship, from, to, notBefore);
            if (best != null) {
                result.add(best);
            }
        }
        result.sort(Comparator.comparingLong(Ride::arrival).thenComparingLong(Ride::departure));
        return result;
    }

    private static Ride bestRide(ShipTimetable ship, Predicate<String> from, Predicate<String> to, long notBefore) {
        ShipRun run = ship.run();
        if (run == null || !run.usable()) {
            return null;
        }
        List<TimedCall> calls = run.calls();
        Ride best = null;
        for (int board = 0; board < run.boardable(); board++) {
            TimedCall start = calls.get(board);
            if (!from.test(start.stationName())) {
                continue;
            }
            long shift = 0;
            if (start.departureTicks() < notBefore) {
                if (run.period() <= 0) {
                    continue;
                }
                long missing = notBefore - start.departureTicks();
                shift = ((missing + run.period() - 1) / run.period()) * run.period();
            }
            for (int alight = board + 1; alight < calls.size(); alight++) {
                String name = calls.get(alight).stationName();
                if (from.test(name) && !to.test(name)) {
                    break; // back at the start: boarding there later is never worse
                }
                if (to.test(name)) {
                    Ride ride = new Ride(ship, board, alight, shift);
                    if (best == null || ride.arrival() < best.arrival()) {
                        best = ride;
                    }
                    break;
                }
            }
        }
        return best;
    }

    /** Stations where a passenger can board one of the ships (the first round of each schedule). */
    public static Set<String> boardingStations(List<ShipTimetable> ships) {
        Set<String> names = new LinkedHashSet<>();
        for (ShipTimetable ship : ships) {
            ShipRun run = ship.run();
            if (run == null || !run.usable()) {
                continue;
            }
            for (int i = 0; i < run.calls().size(); i++) {
                names.add(run.calls().get(i).stationName());
            }
        }
        return names;
    }
}
