package io.github.blaublue1303.airshiptimetable.compat.crn;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import de.mrjulsen.crn.api.core.RailwayBackendApi;
import de.mrjulsen.crn.api.core.ref.LineRef;
import de.mrjulsen.crn.api.core.ref.StationRef;
import de.mrjulsen.crn.api.core.ref.TrainCategoryRef;
import de.mrjulsen.crn.core.navigator.index.TimetableIndex;
import de.mrjulsen.crn.core.navigator.index.Trip;
import de.mrjulsen.crn.core.navigator.index.TripCall;
import de.mrjulsen.crn.core.navigator.index.TripSection;
import de.mrjulsen.crn.core.timing.StopTimes;
import de.mrjulsen.crn.core.util.StationLookup;
import de.mrjulsen.crn.data.settings.GlobalSettings;
import de.mrjulsen.crn.data.settings.StationTag;

import io.github.blaublue1303.airshiptimetable.Config;
import io.github.blaublue1303.airshiptimetable.compat.crn.mixin.TimetableIndexAccessor;
import io.github.blaublue1303.airshiptimetable.timetable.ShipRun;
import io.github.blaublue1303.airshiptimetable.timetable.ShipTimetable;
import io.github.blaublue1303.airshiptimetable.timetable.TimedCall;
import io.github.blaublue1303.airshiptimetable.timetable.TimetableCache;

/**
 * Adds the automated airships to the timetable index that Create Railways Navigator (0.10+) searches routes in.
 *
 * <p>Every ship becomes a "trip" with its predictable stops. Airship stations become stations of the Navigator; if an
 * airship station is in the same Navigator station tag as a train station, both are one stop and passengers can change
 * between airship and train there. The Navigator has no API for this, so the code reads its internals. If anything
 * fails, the integration switches itself off with one warning and the Navigator keeps working with trains only.
 */
public final class NavigatorAirships {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String AIRSHIP_PREFIX = "✈ ";

    private static volatile boolean broken;

    private NavigatorAirships() {
    }

    public static TimetableIndex extend(TimetableIndex index, long now) {
        if (broken || index == null || !Config.navigatorIntegration()) {
            return index;
        }
        List<ShipTimetable> ships = TimetableCache.ships();
        if (ships.isEmpty()) {
            return index;
        }
        try {
            return addShips(index, ships, now);
        } catch (Throwable t) {
            broken = true;
            LOGGER.warn("Airship Timetable: adding airships to the Railways Navigator failed, the Navigator integration is "
                    + "switched off until restart (this version of the Navigator is probably not supported)", t);
            return index;
        }
    }

    private static TimetableIndex addShips(TimetableIndex index, List<ShipTimetable> ships, long now) {
        TimetableIndexAccessor old = (TimetableIndexAccessor) (Object) index;
        Builder builder = new Builder(old);
        long currentTime = RailwayBackendApi.getCurrentTime();
        int added = 0;
        for (ShipTimetable ship : ships) {
            Trip trip = toTrip(ship, currentTime, builder);
            if (trip != null && (trip.repeats() || trip.lastArrival() >= now)) {
                builder.trips.add(trip);
                added++;
            }
        }
        if (added == 0) {
            return index;
        }
        return builder.finish(old.airshiptimetable$builtAt(), old.airshiptimetable$buildDurationMs());
    }

    private static Trip toTrip(ShipTimetable ship, long currentTime, Builder builder) {
        ShipRun run = ship.run();
        if (run == null || !run.usable()) {
            return null;
        }
        // The Navigator's blacklists work by name, so they apply to airships and airship stations too.
        GlobalSettings settings = GlobalSettings.getInstance();
        if (settings.isTrainBlacklisted(ship.shipName())) {
            return null;
        }
        List<TimedCall> kept = new ArrayList<>();
        int boardable = 0;
        for (int i = 0; i < run.calls().size(); i++) {
            TimedCall call = run.calls().get(i);
            if (call.stationName() == null || call.stationName().isBlank()) {
                return null;
            }
            if (settings.isStationBlacklisted(call.stationName())) {
                continue; // the ship still flies there, but passengers can't get on or off
            }
            kept.add(call);
            if (i < run.boardable()) {
                boardable++;
            }
        }
        if (kept.size() < 2 || boardable <= 0) {
            return null;
        }

        StationRef last = StationRef.of(kept.get(kept.size() - 1).stationName());
        TripSection section = new TripSection(0, LineRef.NONE, TrainCategoryRef.NONE, last, true);
        String title = ship.scheduleTitle() == null ? "" : ship.scheduleTitle();

        List<TripCall> tripCalls = new ArrayList<>(kept.size());
        for (TimedCall call : kept) {
            StationRef station = StationRef.of(call.stationName());
            long arrival = currentTime + call.arrivalTicks();
            long departure = currentTime + call.departureTicks();
            tripCalls.add(new TripCall(builder.nodeOf(station), station, station, call.entryIndex(), call.entryIndex(),
                    new StopTimes(arrival, departure, departure), arrival, departure, call.lap(), section, title));
        }
        String name = AIRSHIP_PREFIX + ship.shipName();
        return new Trip(ship.transponderId(), ship.transponderId(), name, name, null, run.period(), tripCalls,
                boardable);
    }

    /** Same node rules as the Navigator's own index builder, on copies of the existing index. */
    private static final class Builder {
        private final List<StationRef> stations;
        private final Map<String, Integer> nodeByKey;
        private final Map<String, Integer> nodeByStation;
        private final Map<String, Integer> nodeByTagName;
        private final List<Trip> trips;

        Builder(TimetableIndexAccessor old) {
            stations = new ArrayList<>(old.airshiptimetable$stations());
            nodeByKey = new HashMap<>(old.airshiptimetable$nodeByKey());
            nodeByStation = new HashMap<>(old.airshiptimetable$nodeByStation());
            nodeByTagName = new HashMap<>(old.airshiptimetable$nodeByTagName());
            trips = new ArrayList<>(old.airshiptimetable$trips());
        }

        int nodeOf(StationRef station) {
            String key = station.hasTag() ? "#" + station.tagId() : "@" + station.name();
            Integer existing = nodeByKey.get(key);
            if (existing != null) {
                nodeByStation.putIfAbsent(station.name(), existing);
                return existing;
            }
            int node = stations.size();
            stations.add(station);
            nodeByKey.put(key, node);
            nodeByStation.put(station.name(), node);
            if (station.hasTag()) {
                StationTag tag = StationLookup.findTag(station.name());
                if (tag != null) {
                    for (String member : tag.getAllStationNames()) {
                        nodeByStation.putIfAbsent(member, node);
                    }
                }
                nodeByTagName.putIfAbsent(station.tagName().toLowerCase(), node);
            }
            return node;
        }

        TimetableIndex finish(long builtAt, long buildDurationMs) {
            List<List<TimetableIndex.Boarding>> boardings = new ArrayList<>(stations.size());
            for (int i = 0; i < stations.size(); i++) {
                boardings.add(new ArrayList<>());
            }
            for (int tripIndex = 0; tripIndex < trips.size(); tripIndex++) {
                Trip trip = trips.get(tripIndex);
                for (int call = 0; call < trip.boardableCalls(); call++) {
                    boardings.get(trip.call(call).node()).add(new TimetableIndex.Boarding(tripIndex, call));
                }
            }
            List<List<TimetableIndex.Boarding>> byNode = new ArrayList<>(boardings.size());
            for (List<TimetableIndex.Boarding> list : boardings) {
                byNode.add(List.copyOf(list));
            }
            return TimetableIndexAccessor.airshiptimetable$create(List.copyOf(stations), Map.copyOf(nodeByKey),
                    Map.copyOf(nodeByStation), Map.copyOf(nodeByTagName), List.copyOf(trips), List.copyOf(byNode),
                    builtAt, buildDurationMs);
        }
    }
}
