package io.github.blaublue1303.airshiptimetable.timetable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Remembers how long ships really stayed at stops whose stay can't be predicted (cargo, redstone, ...), and estimates
 * the next stay as the middle one (median) of the last few visits. Pure Java, unit tested.
 */
public final class StayMemory {
    public static final int SAMPLES = 5;
    private static final int MAX_STOPS = 2000;

    /** Access order, so the stops that are no longer visited are forgotten first. */
    private final Map<String, long[]> stays = new LinkedHashMap<>(16, 0.75F, true);

    public void record(String stop, long ticks) {
        if (ticks < 0) {
            return;
        }
        long[] old = stays.getOrDefault(stop, new long[0]);
        long[] next = Arrays.copyOfRange(old, old.length >= SAMPLES ? old.length - SAMPLES + 1 : 0, old.length + 1);
        next[next.length - 1] = ticks;
        put(stop, next);
    }

    public long estimate(String stop) {
        long[] samples = stays.get(stop);
        if (samples == null || samples.length == 0) {
            return Leg.UNKNOWN;
        }
        long[] sorted = samples.clone();
        Arrays.sort(sorted);
        return sorted[(sorted.length - 1) / 2];
    }

    public void put(String stop, long[] samples) {
        stays.put(stop, samples.clone());
        while (stays.size() > MAX_STOPS) {
            var oldest = stays.keySet().iterator();
            oldest.next();
            oldest.remove();
        }
    }

    public void clear() {
        stays.clear();
    }

    /** All stops with their samples, least recently used first. */
    public List<Map.Entry<String, long[]>> entries() {
        return new ArrayList<>(stays.entrySet());
    }
}
