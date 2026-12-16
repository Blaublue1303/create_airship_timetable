package io.github.blaublue1303.airshiptimetable.timetable;

import java.util.List;

/**
 * The stops of a ship whose times can be predicted exactly, for route planning.
 *
 * <p>The list ends at the first stop whose stay can't be predicted (cargo, redstone and similar conditions):
 * a passenger can still get off there, but no later time is reliable.
 *
 * @param calls     stops in order, at most two rounds of a looping schedule
 * @param boardable how many of the first calls a passenger may board at (later ones are only for getting off)
 * @param period    length of one round in ticks if the schedule loops and every time in it is known, else 0
 */
public record ShipRun(List<TimedCall> calls, int boardable, long period) {
    public static final ShipRun EMPTY = new ShipRun(List.of(), 0, 0);

    public ShipRun {
        calls = List.copyOf(calls);
    }

    public boolean usable() {
        return calls.size() >= 2 && boardable > 0;
    }
}
