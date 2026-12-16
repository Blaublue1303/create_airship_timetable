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
                } else {
                    earliest = true; // stay length unknown: count it as zero, the time becomes "at the earliest"
                }
                time = next.travelKnown() ? time + next.travelTicks() : Leg.UNKNOWN;
            }
            waited = 0;
            result.add(new Arrival(next.stationId(), next.stationName(), time, time >= 0 && earliest,
                    nextName(legs, nextIndex, loop)));
            index = nextIndex;
        }
        return result;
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
