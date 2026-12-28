package io.github.blaublue1303.airshiptimetable.timetable;

import java.util.ArrayList;
import java.util.List;

/**
 * Turns a schedule plus the ship's progress into arrival times. Pure Java, no Minecraft classes, so it is unit tested.
 *
 * <p>Automated Logistics replays a recorded route at the recorded speed, so the flight time of a leg is the
 * time span of its recording. The stay at a station is known for timed delays only.
 */
public final class EtaCalculator {
    private EtaCalculator() {
    }

    /**
     * @param legs          schedule entries in order
     * @param currentIndex  entry the ship is working on (flying to, or waiting at, its station)
     * @param progressTicks how long the ship has been flying on the current leg
     * @param atTarget      true when the ship has reached the current leg's station and waits there
     * @param waitedTicks   how long it has been waiting there (only used when {@code atTarget})
     * @param loop          whether the schedule starts over after the last entry
     * @return one arrival per upcoming stop, at most one full round
     */
    public static List<Arrival> arrivals(List<Leg> legs, int currentIndex, long progressTicks, boolean atTarget,
                                         long waitedTicks, boolean loop) {
        List<Arrival> result = new ArrayList<>();
        if (legs.isEmpty() || currentIndex < 0 || currentIndex >= legs.size()) {
            return result;
        }
        long time;
        boolean earliest = false;
        boolean approximate = false;
        Leg current = legs.get(currentIndex);
        if (atTarget) {
            time = 0;
        } else if (current.travelKnown()) {
            time = Math.max(0, current.travelTicks() - Math.max(0, progressTicks));
        } else {
            time = Leg.UNKNOWN;
        }
        result.add(new Arrival(current.stationId(), current.stationName(), time, false,
                nextName(legs, currentIndex, loop)));

        int index = currentIndex;
        long waited = atTarget ? Math.max(0, waitedTicks) : 0;
        for (int step = 1; step < legs.size(); step++) {
            Leg stay = legs.get(index);
            int nextIndex = index + 1;
            if (nextIndex >= legs.size()) {
                if (!loop) {
                    break;
                }
                nextIndex = 0;
            }
            Leg next = legs.get(nextIndex);
            if (time >= 0) {
                if (stay.waitKnown()) {
                    time += Math.max(0, stay.waitTicks() - waited);
                } else if (stay.estimateTicks() >= waited && stay.estimateTicks() >= 0) {
                    time += stay.estimateTicks() - waited;
                    approximate = true; // learned from earlier visits
                } else {
                    earliest = true; // stay length unknown: count it as zero, the time becomes "at the earliest"
                }
                time = next.travelKnown() ? time + next.travelTicks() : Leg.UNKNOWN;
            }
            waited = 0;
            result.add(new Arrival(next.stationId(), next.stationName(), time, time >= 0 && earliest && !approximate,
                    nextName(legs, nextIndex, loop), time >= 0 && approximate));
            index = nextIndex;
        }
        return result;
    }

    /**
     * Stops with exact times for route planning. Same inputs as {@link #arrivals}.
     *
     * <p>Unlike {@link #arrivals} this never guesses: it stops at the first flight or stay whose length is unknown.
     * A looping schedule is followed for two rounds so a passenger can ride past the end of the schedule.
     */
    public static ShipRun run(List<Leg> legs, int currentIndex, long progressTicks, boolean atTarget,
                              long waitedTicks, boolean loop) {
        return run(legs, currentIndex, progressTicks, atTarget, waitedTicks, loop, false);
    }

    /** @param learned also use stay lengths learned from earlier visits, so such a stop no longer ends the ride */
    public static ShipRun run(List<Leg> legs, int currentIndex, long progressTicks, boolean atTarget,
                              long waitedTicks, boolean loop, boolean learned) {
        int n = legs.size();
        if (n == 0 || currentIndex < 0 || currentIndex >= n) {
            return ShipRun.EMPTY;
        }
        Leg current = legs.get(currentIndex);
        long time;
        if (atTarget) {
            time = 0;
        } else if (current.travelKnown()) {
            time = Math.max(0, current.travelTicks() - Math.max(0, progressTicks));
        } else {
            return ShipRun.EMPTY;
        }

        List<TimedCall> calls = new ArrayList<>();
        int maxCalls = loop ? 2 * n : n - currentIndex;
        int index = currentIndex;
        long waited = atTarget ? Math.max(0, waitedTicks) : 0;
        for (int step = 0; step < maxCalls; step++) {
            Leg stay = legs.get(index);
            int lap = (currentIndex + step) / n;
            long length = stayLength(stay, learned);
            if (length < 0 || (!stay.waitKnown() && length < waited)) {
                calls.add(new TimedCall(stay.stationId(), stay.stationName(), index, time, time, lap));
                break;
            }
            long departure = time + Math.max(0, length - waited);
            calls.add(new TimedCall(stay.stationId(), stay.stationName(), index, time, departure, lap));
            waited = 0;

            int nextIndex = index + 1;
            if (nextIndex >= n) {
                if (!loop) {
                    break;
                }
                nextIndex = 0;
            }
            Leg next = legs.get(nextIndex);
            if (!next.travelKnown()) {
                break;
            }
            time = departure + next.travelTicks();
            index = nextIndex;
        }

        long period = 0;
        if (loop) {
            for (Leg leg : legs) {
                if (!leg.travelKnown() || stayLength(leg, learned) < 0) {
                    period = 0;
                    break;
                }
                period += leg.travelTicks() + stayLength(leg, learned);
            }
        }
        // Board only during the first round; the second round is there so a trip can run past the schedule's end.
        int boardable = Math.min(Math.max(0, calls.size() - 1), loop ? n : calls.size());
        return new ShipRun(calls, boardable, period);
    }

    private static long stayLength(Leg leg, boolean learned) {
        return leg.waitKnown() ? leg.waitTicks() : learned ? leg.estimateTicks() : Leg.UNKNOWN;
    }

    private static String nextName(List<Leg> legs, int index, boolean loop) {
        int next = index + 1;
        if (next >= legs.size()) {
            if (!loop) {
                return "";
            }
            next = 0;
        }
        return legs.get(next).stationName();
    }

    /** Stay length of an entry from its condition groups (groups are alternatives, conditions in a group all must hold). */
    public static long waitTicks(List<List<Long>> groups) {
        if (groups.isEmpty()) {
            return 0;
        }
        long best = Long.MAX_VALUE;
        for (List<Long> group : groups) {
            long groupTime = 0;
            for (long condition : group) {
                if (condition < 0) {
                    return Leg.UNKNOWN; // any unpredictable alternative could finish first
                }
                groupTime = Math.max(groupTime, condition);
            }
            best = Math.min(best, groupTime);
        }
        return best;
    }

    /** Like {@link #nearestPoint} but only looks at points from index {@code from} on (the ship never flies backwards). */
    public static int nearestPointFrom(double[][] points, int from, double x, double y, double z) {
        int start = Math.max(0, Math.min(from, points.length - 1));
        int best = -1;
        double bestDistance = Double.MAX_VALUE;
        for (int i = start; i < points.length; i++) {
            double dx = points[i][0] - x;
            double dy = points[i][1] - y;
            double dz = points[i][2] - z;
            double d = dx * dx + dy * dy + dz * dz;
            if (d < bestDistance) {
                bestDistance = d;
                best = i;
            }
        }
        return best;
    }

    /** Index of the recorded point closest to {@code pos}; points are flat {x, y, z} triples. */
    public static int nearestPoint(double[][] points, double x, double y, double z) {
        int best = -1;
        double bestDistance = Double.MAX_VALUE;
        for (int i = 0; i < points.length; i++) {
            double dx = points[i][0] - x;
            double dy = points[i][1] - y;
            double dz = points[i][2] - z;
            double d = dx * dx + dy * dy + dz * dz;
            if (d < bestDistance) {
                bestDistance = d;
                best = i;
            }
        }
        return best;
    }
}
