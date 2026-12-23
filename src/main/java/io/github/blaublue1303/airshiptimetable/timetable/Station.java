package io.github.blaublue1303.airshiptimetable.timetable;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** A station with its block position. */
public record Station(String name, int x, int y, int z) {
    public static Optional<Station> nearest(List<Station> stations, double px, double py, double pz) {
        return stations.stream().min(Comparator.comparingDouble(s -> s.distanceSquared(px, py, pz)));
    }

    public double distanceSquared(double px, double py, double pz) {
        double dx = x + 0.5 - px;
        double dy = y + 0.5 - py;
        double dz = z + 0.5 - pz;
        return dx * dx + dy * dy + dz * dz;
    }
}
