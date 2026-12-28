package io.github.blaublue1303.airshiptimetable.timetable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Decides which arrivals a player who watches a station still has to be told about. Pure Java, unit tested. */
public final class ArrivalWatch {
    /** A ship is only announced again after it was at least this much further away than the lead time. */
    private static final long REARM_TICKS = 200;

    private final Set<String> announced = new HashSet<>();

    private static String key(BoardEntry entry) {
        return (entry.transponderId() == null ? entry.shipName() : entry.transponderId().toString())
                + "|" + entry.arrival().stationId();
    }

    /** The boards of several watched stations as one, each visit once. */
    public static List<BoardEntry> merge(List<List<BoardEntry>> boards) {
        Map<String, BoardEntry> merged = new LinkedHashMap<>();
        for (List<BoardEntry> board : boards) {
            for (BoardEntry entry : board) {
                merged.putIfAbsent(key(entry), entry);
            }
        }
        return new ArrayList<>(merged.values());
    }

    /**
     * @param board     next arrival of each ship at the watched station(s)
     * @param leadTicks how long before the arrival to announce it
     * @return arrivals to announce now, each visit only once
     */
    public List<BoardEntry> due(List<BoardEntry> board, long leadTicks) {
        List<BoardEntry> due = new ArrayList<>();
        Set<String> listed = new HashSet<>();
        for (BoardEntry entry : board) {
            // By transponder, because several ships may have the same name.
            String key = key(entry);
            listed.add(key);
            Arrival arrival = entry.arrival();
            if (!arrival.predictable()) {
                continue;
            }
            // "At the earliest" times are too vague to announce, except when the ship is there.
            if (arrival.etaTicks() <= leadTicks && (!arrival.earliest() || arrival.etaTicks() == 0)) {
                if (announced.add(key)) {
                    due.add(entry);
                }
            } else if (arrival.etaTicks() > leadTicks + REARM_TICKS) {
                announced.remove(key);
            }
        }
        announced.retainAll(listed);
        return due;
    }
}
