package io.github.blaublue1303.airshiptimetable.compat.crn091;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.simibubi.create.content.trains.entity.TrainIconType;

import de.mrjulsen.crn.data.StationTag;
import de.mrjulsen.crn.data.TrainInfo;
import de.mrjulsen.crn.data.UserSettings;
import de.mrjulsen.crn.data.navigation.NavigableGraph;
import de.mrjulsen.crn.data.navigation.Route;
import de.mrjulsen.crn.data.navigation.RoutePart;
import de.mrjulsen.crn.data.storage.GlobalSettings;
import de.mrjulsen.crn.data.train.TrainState;
import de.mrjulsen.crn.data.train.TrainStop;
import de.mrjulsen.crn.util.ModUtils;

import io.github.blaublue1303.airshiptimetable.Config;
import io.github.blaublue1303.airshiptimetable.timetable.AirConnections;
import io.github.blaublue1303.airshiptimetable.timetable.AirConnections.Ride;
import io.github.blaublue1303.airshiptimetable.timetable.ShipTimetable;
import io.github.blaublue1303.airshiptimetable.timetable.TimedCall;
import io.github.blaublue1303.airshiptimetable.timetable.TimetableCache;

/**
 * Airship routes for Create Railways Navigator 0.9.x.
 *
 * <p>The 0.9 route search only knows real Create trains, so airships can't take part in it. Instead, after the
 * Navigator has searched, this adds:
 * <ul>
 * <li>direct airship rides from start to destination,</li>
 * <li>train to an airship station, then airship to the destination,</li>
 * <li>airship to a station, then train to the destination.</li>
 * </ul>
 * An airship station and a train station count as the same stop if they have the same name or are in the same
 * Navigator station tag. If anything fails, the integration switches itself off with one warning.
 */
public final class LegacyNavigatorAirships {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String AIRSHIP_PREFIX = "✈ ";
    private static final int MAX_DIRECT = 3;
    /** Every changing station costs a full train route search, so only a few are tried. */
    private static final int MAX_TRANSFER_STATIONS = 4;

    private static final ThreadLocal<Boolean> SEARCHING = ThreadLocal.withInitial(() -> false);
    private static volatile boolean broken;

    private LegacyNavigatorAirships() {
    }

    public static List<Route> extend(List<Route> routes, StationTag start, StationTag destination, UUID playerId,
                                     boolean avoidTransfers) {
        if (broken || SEARCHING.get() || start == null || destination == null || !Config.navigatorIntegration()) {
            return routes;
        }
        List<ShipTimetable> ships = TimetableCache.ships();
        if (ships.isEmpty()) {
            return routes;
        }
        SEARCHING.set(true);
        try {
            List<Route> extra = airshipRoutes(ships, start, destination, playerId, avoidTransfers);
            if (extra.isEmpty()) {
                return routes;
            }
            List<Route> all = new ArrayList<>(routes == null ? List.of() : routes);
            all.addAll(extra);
            // Same order as the Navigator's own result: by departure.
            all.sort(Comparator.comparingLong((Route r) -> r.getStart().getScheduledDepartureTime())
                    .thenComparingLong(r -> r.getEnd().getScheduledArrivalTime()));
            return all;
        } catch (Throwable t) {
            broken = true;
            LOGGER.warn("Airship Timetable: adding airships to the Railways Navigator failed, the Navigator integration is "
                    + "switched off until restart (this version of the Navigator is probably not supported)", t);
            return routes;
        } finally {
            SEARCHING.set(false);
        }
    }

    private static List<Route> airshipRoutes(List<ShipTimetable> ships, StationTag start, StationTag destination,
                                             UUID playerId, boolean avoidTransfers) {
        UserSettings settings = UserSettings.getSettingsFor(playerId, true);
        long departIn = Math.max(0, settings.navigationDepartureInTicks.getValue());
        long transferTime = Math.max(0, settings.navigationTransferTime.getValue());
        long now = ModUtils.getTransformedWorldTime();
        GlobalSettings global = GlobalSettings.getInstance();

        List<Route> result = new ArrayList<>();

        // 1. Airship only.
        List<Ride> direct = AirConnections.rides(ships, start::contains, destination::contains, departIn);
        for (int i = 0; i < Math.min(MAX_DIRECT, direct.size()); i++) {
            result.add(new Route(new ArrayList<>(List.of(part(direct.get(i), now, global))), false));
        }

        // Changing stations: where an airship stops, other than start and destination.
        List<String> stations = new ArrayList<>();
        for (String name : AirConnections.boardingStations(ships)) {
            if (!start.contains(name) && !destination.contains(name)) {
                stations.add(name);
            }
        }

        // 2. Train, then airship to the destination.
        int tried = 0;
        for (String station : stations) {
            if (tried >= MAX_TRANSFER_STATIONS) {
                break;
            }
            if (AirConnections.rides(ships, station::equals, destination::contains, 0).isEmpty()) {
                continue;
            }
            tried++;
            StationTag change = global.getOrCreateStationTagFor(station);
            for (Route train : NavigableGraph.searchRoutes(start, change, playerId, avoidTransfers)) {
                long arrival = train.getEnd().getScheduledArrivalTime() - now;
                List<Ride> rides = AirConnections.rides(ships, station::equals, destination::contains,
                        arrival + transferTime);
                if (!rides.isEmpty()) {
                    List<RoutePart> parts = new ArrayList<>(train.getParts());
                    parts.add(part(rides.get(0), now, global));
                    result.add(new Route(parts, false));
                    break;
                }
            }
        }

        // 3. Airship, then train to the destination.
        tried = 0;
        for (String station : stations) {
            if (tried >= MAX_TRANSFER_STATIONS) {
                break;
            }
            List<Ride> rides = AirConnections.rides(ships, start::contains, station::equals, departIn);
            if (rides.isEmpty()) {
                continue;
            }
            tried++;
            Ride ride = rides.get(0);
            StationTag change = global.getOrCreateStationTagFor(station);
            for (Route train : NavigableGraph.searchRoutes(change, destination, playerId, avoidTransfers)) {
                long departure = train.getStart().getScheduledDepartureTime() - now;
                if (departure >= ride.arrival() + transferTime) {
                    List<RoutePart> parts = new ArrayList<>();
                    parts.add(part(ride, now, global));
                    parts.addAll(train.getParts());
                    result.add(new Route(parts, false));
                    break;
                }
            }
        }
        return result;
    }

    private static RoutePart part(Ride ride, long now, GlobalSettings global) {
        ShipTimetable ship = ride.ship();
        List<TimedCall> calls = ride.calls();
        String terminus = calls.get(calls.size() - 1).stationName();
        String title = ship.scheduleTitle() == null || ship.scheduleTitle().isBlank() ? terminus : ship.scheduleTitle();
        List<TrainStop> stops = new ArrayList<>(calls.size());
        for (TimedCall call : calls) {
            long arrival = now + call.arrivalTicks() + ride.shift();
            long departure = now + call.departureTicks() + ride.shift();
            StationTag.ClientStationTag tag = global.getOrCreateStationTagFor(call.stationName())
                    .getClientTag(call.stationName());
            stops.add(new TrainStop(call.entryIndex(), 0, ship.transponderId(), AIRSHIP_PREFIX + ship.shipName(),
                    TrainIconType.getDefault(), TrainInfo.empty(), title, !title.equals(terminus), terminus,
                    (int) Math.max(0, call.departureTicks() - call.arrivalTicks()), false, departure, arrival, call.lap(),
                    tag, arrival, departure, call.lap(), tag, (int) Math.max(0, arrival - now), TrainState.BEFORE));
        }
        return new RoutePart(ship.transponderId(), ship.transponderId(), stops, stops);
    }
}
