package io.github.blaublue1303.airshiptimetable.compat.crn.mixin;

import java.util.List;
import java.util.Map;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import de.mrjulsen.crn.api.core.ref.StationRef;
import de.mrjulsen.crn.core.navigator.index.TimetableIndex;
import de.mrjulsen.crn.core.navigator.index.Trip;

/** Read the parts of the Navigator's timetable index and build a new one. Only applied if the Navigator is installed. */
@Mixin(value = TimetableIndex.class, remap = false)
public interface TimetableIndexAccessor {
    @Accessor("stations")
    List<StationRef> airshiptimetable$stations();

    @Accessor("nodeByKey")
    Map<String, Integer> airshiptimetable$nodeByKey();

    @Accessor("nodeByStation")
    Map<String, Integer> airshiptimetable$nodeByStation();

    @Accessor("nodeByTagName")
    Map<String, Integer> airshiptimetable$nodeByTagName();

    @Accessor("trips")
    List<Trip> airshiptimetable$trips();

    @Accessor("boardings")
    List<List<TimetableIndex.Boarding>> airshiptimetable$boardings();

    @Accessor("builtAt")
    long airshiptimetable$builtAt();

    @Accessor("buildDurationMs")
    long airshiptimetable$buildDurationMs();

    @Invoker("<init>")
    static TimetableIndex airshiptimetable$create(List<StationRef> stations, Map<String, Integer> nodeByKey,
                                                 Map<String, Integer> nodeByStation, Map<String, Integer> nodeByTagName,
                                                 List<Trip> trips, List<List<TimetableIndex.Boarding>> boardings,
                                                 long builtAt, long buildDurationMs) {
        throw new AssertionError("mixin not applied");
    }
}
