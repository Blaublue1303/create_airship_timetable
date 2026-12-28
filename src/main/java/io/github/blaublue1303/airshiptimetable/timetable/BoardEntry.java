package io.github.blaublue1303.airshiptimetable.timetable;

/** One line of a departure board: which ship comes when, and where it goes afterwards. */
public record BoardEntry(String shipName, String scheduleTitle, Arrival arrival, java.util.UUID transponderId) {
    public BoardEntry(String shipName, String scheduleTitle, Arrival arrival) {
        this(shipName, scheduleTitle, arrival, null);
    }
}
