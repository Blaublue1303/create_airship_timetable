package io.github.blaublue1303.airshiptimetable.aal;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import io.github.blaublue1303.airshiptimetable.Config;
import io.github.blaublue1303.airshiptimetable.timetable.Arrival;
import io.github.blaublue1303.airshiptimetable.timetable.EtaCalculator;
import io.github.blaublue1303.airshiptimetable.timetable.Leg;
import io.github.blaublue1303.airshiptimetable.timetable.ShipRun;
import io.github.blaublue1303.airshiptimetable.timetable.ShipTimetable;
import io.github.blaublue1303.airshiptimetable.timetable.Station;
import io.github.blaublue1303.airshiptimetable.timetable.StayMemory;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

import net.sprocketgames.create_aeronautics_automated_logistics.block.entity.AirshipStationBlockEntity;
import net.sprocketgames.create_aeronautics_automated_logistics.identity.AirshipStationRegistry;
import net.sprocketgames.create_aeronautics_automated_logistics.route.AirshipSchedule;
import net.sprocketgames.create_aeronautics_automated_logistics.route.AirshipScheduleCondition;
import net.sprocketgames.create_aeronautics_automated_logistics.route.AirshipScheduleEntry;
import net.sprocketgames.create_aeronautics_automated_logistics.route.RouteId;
import net.sprocketgames.create_aeronautics_automated_logistics.route.RoutePoint;
import net.sprocketgames.create_aeronautics_automated_logistics.route.RouteSegment;
import net.sprocketgames.create_aeronautics_automated_logistics.route.RouteSegmentResolver;
import net.sprocketgames.create_aeronautics_automated_logistics.route.WaitCondition;
import net.sprocketgames.create_aeronautics_automated_logistics.service.AirshipScheduleExecutionService;
import net.sprocketgames.create_aeronautics_automated_logistics.service.AutomatedLogisticsServices;
import net.sprocketgames.create_aeronautics_automated_logistics.service.VehicleRoutePlaybackService;

/**
 * The only class that touches Create Aeronautics: Automated Logistics.
 *
 * <p>Automated Logistics has no official API. Public classes are used where they exist (segments, playback
 * summaries, statuses). The running schedules themselves are only kept in a private map, which is read by
 * reflection. If anything here no longer matches the installed version, the bridge switches itself off with one
 * log warning instead of crashing the server.
 */
public final class AalBridge {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static boolean disabled;
    private static Field activeSchedulesField;
    private static final Map<String, Method> ACCESSORS = new HashMap<>();

    /** Per ship: when we first saw it on its current route / waiting at its current station (game time). */
    private static final Map<UUID, Progress> PROGRESS = new HashMap<>();

    /**
     * @param sawArrival we saw the ship arrive, so the time since then is the whole stay
     * @param stop       key under which the stay is learned, null if the stay is predictable anyway
     */
    private record Progress(int entryIndex, Optional<RouteId> routeId, boolean waiting, long since, int lastPoint,
                            boolean sawArrival, String stop) {
    }

    private AalBridge() {
    }

    public static boolean isDisabled() {
        return disabled;
    }

    /** Builds the timetable of every running automated ship. Never throws. */
    public static List<ShipTimetable> collect(MinecraftServer server, StayMemory stays) {
        if (disabled) {
            return List.of();
        }
        try {
            return collectUnsafe(server, stays);
        } catch (Throwable t) {
            disable(t);
            return List.of();
        }
    }

    private static List<ShipTimetable> collectUnsafe(MinecraftServer server, StayMemory stays) throws ReflectiveOperationException {
        AutomatedLogisticsServices.ensureRuntimeLoaded(server);
        AirshipScheduleExecutionService schedules = AutomatedLogisticsServices.SCHEDULES;
        Map<?, ?> active = activeSchedules(schedules);

        Map<RouteId, VehicleRoutePlaybackService.RuntimePlaybackSummary> playbacks = new HashMap<>();
        for (VehicleRoutePlaybackService.RuntimePlaybackSummary summary :
                AutomatedLogisticsServices.PLAYBACK.runtimePlaybackSummaries(server)) {
            playbacks.put(summary.routeId(), summary);
        }
        Map<UUID, String> shipNames = new HashMap<>();
        for (AirshipScheduleExecutionService.ScheduleRuntimeSummary summary : schedules.runtimeScheduleSummaries()) {
            shipNames.put(summary.transponderId(), summary.shipName());
        }

        List<ShipTimetable> result = new ArrayList<>();
        java.util.Set<UUID> seen = new java.util.HashSet<>();
        for (Object entry : active.values()) {
            UUID transponderId = (UUID) read(entry, "transponderId");
            @SuppressWarnings("unchecked")
            ResourceKey<Level> dimension = (ResourceKey<Level>) read(entry, "dimension");
            AirshipSchedule schedule = (AirshipSchedule) read(entry, "schedule");
            UUID currentStationId = (UUID) read(entry, "currentStationId");
            int entryIndex = (Integer) read(entry, "entryIndex");
            @SuppressWarnings("unchecked")
            Optional<RouteId> routeId = (Optional<RouteId>) read(entry, "activeRouteId");
            ServerLevel level = server.getLevel(dimension);
            if (level == null || schedule.entries().isEmpty()) {
                continue;
            }
            seen.add(transponderId);
            try {
                result.add(timetableFor(level, transponderId, shipNames.getOrDefault(transponderId, schedule.assignedShipName()),
                        schedule, currentStationId, entryIndex, routeId, playbacks, stays));
            } catch (RuntimeException e) {
                LOGGER.debug("Skipping airship {} in the timetable", transponderId, e);
            }
        }
        PROGRESS.keySet().retainAll(seen);
        return result;
    }

    private static ShipTimetable timetableFor(ServerLevel level, UUID transponderId, String shipName, AirshipSchedule schedule,
                                              UUID currentStationId, int entryIndex, Optional<RouteId> routeId,
                                              Map<RouteId, VehicleRoutePlaybackService.RuntimePlaybackSummary> playbacks,
                                              StayMemory stays) {
        List<AirshipScheduleEntry> entries = schedule.entries();
        int index = Math.floorMod(entryIndex, entries.size());

        List<Leg> legs = new ArrayList<>(entries.size());
        List<Optional<RouteSegment>> segments = new ArrayList<>(entries.size());
        for (int i = 0; i < entries.size(); i++) {
            AirshipScheduleEntry e = entries.get(i);
            UUID target = e.targetStationId().orElse(null);
            UUID start;
            if (i == index) {
                start = currentStationId;
            } else {
                int previous = i - 1 < 0 ? entries.size() - 1 : i - 1;
                start = entries.get(previous).targetStationId().orElse(null);
            }
            Optional<RouteSegment> segment = start == null || target == null
                    ? Optional.empty()
                    : RouteSegmentResolver.scheduledSegment(level, start, target, e.pinnedSegmentId(), transponderId);
            segments.add(segment);
            long travel = segment.map(AalBridge::duration).orElse(Leg.UNKNOWN);
            long wait = waitTicks(e);
            long estimate = wait < 0 ? stays.estimate(stopKey(transponderId, i, e)) : Leg.UNKNOWN;
            legs.add(new Leg(target, e.displayStationName(), travel, wait, estimate));
        }

        // The playback of a schedule entry covers the flight and the stay at the target station.
        VehicleRoutePlaybackService.RuntimePlaybackSummary playback = routeId.map(playbacks::get).orElse(null);
        String state = playback == null ? "" : playback.state();
        boolean waiting = state.equals("WAITING") || state.equals("DOCKED") || state.equals("COMPLETED");
        boolean paused = state.equals("PAUSED");
        long now = level.getGameTime();
        Progress progress = PROGRESS.get(transponderId);
        if (paused && progress != null && progress.entryIndex() == index) {
            // Keep what we know, but a stay with a pause in it says nothing about the usual stay.
            progress = new Progress(index, progress.routeId(), progress.waiting(), progress.since(), progress.lastPoint(),
                    false, progress.stop());
            PROGRESS.put(transponderId, progress);
            waiting = progress.waiting();
        } else if (progress == null || progress.entryIndex() != index || !progress.routeId().equals(routeId)
                || progress.waiting() != waiting) {
            if (progress != null && progress.entryIndex() != index && progress.waiting() && progress.sawArrival()
                    && progress.stop() != null) {
                stays.record(progress.stop(), now - progress.since()); // the ship just left that stop
            }
            boolean arrived = waiting && progress != null && !progress.waiting() && progress.entryIndex() == index;
            String stop = legs.get(index).waitKnown() ? null : stopKey(transponderId, index, entries.get(index));
            progress = new Progress(index, routeId, waiting, now, 0, arrived, stop);
            PROGRESS.put(transponderId, progress);
        }

        long flown = now - progress.since();
        Vec3 position = playback == null ? null : playback.position().orElse(null);
        if (!waiting && position != null && segments.get(index).isPresent()) {
            int point = flownPoint(segments.get(index).get(), position, progress.lastPoint());
            PROGRESS.put(transponderId, new Progress(index, progress.routeId(), waiting, progress.since(), point,
                    progress.sawArrival(), progress.stop()));
            flown = flownTicks(segments.get(index).get(), point);
        }

        long waited = now - progress.since();
        List<Arrival> arrivals = EtaCalculator.arrivals(legs, index, flown, waiting, waited, schedule.loop());
        ShipRun run = EtaCalculator.run(legs, index, flown, waiting, waited, schedule.loop(),
                Config.navigatorLearnedStays());
        ShipTimetable timetable = new ShipTimetable(transponderId,
                shipName == null || shipName.isBlank() ? "?" : shipName,
                schedule.title(), level.dimension().location().toString(), arrivals, run);
        return paused ? timetable.asPaused() : timetable;
    }

    /** Changes when the stop's conditions are edited, so old stays are not used for new conditions. */
    private static String stopKey(UUID transponderId, int index, AirshipScheduleEntry entry) {
        StringBuilder conditions = new StringBuilder();
        for (List<AirshipScheduleCondition> group : entry.conditionGroups()) {
            for (AirshipScheduleCondition condition : group) {
                conditions.append(condition.waitCondition().type().name()).append(',');
            }
            conditions.append(';');
        }
        if (entry.conditionGroups().isEmpty()) {
            conditions.append(entry.waitCondition().type().name());
        }
        return transponderId + "|" + index + "|" + entry.targetStationId().orElse(null) + "|" + conditions;
    }

    /** All stations of one dimension, airship and other transport types. */
    public static List<Station> stations(ResourceKey<Level> dimension) {
        if (disabled) {
            return List.of();
        }
        try {
            return AirshipStationRegistry.allStations().stream()
                    .filter(s -> s.dimension().equals(dimension) && !s.stationName().isBlank())
                    .map(s -> new Station(s.stationName(), s.stationPos().getX(), s.stationPos().getY(), s.stationPos().getZ()))
                    .toList();
        } catch (Throwable t) {
            disable(t);
            return List.of();
        }
    }

    /**
     * Checks everything that is read by reflection, without needing a running ship. For the self test.
     *
     * @return null if it all matches, else what is missing
     */
    public static String verify() {
        try {
            Field field = AirshipScheduleExecutionService.class.getDeclaredField("activeSchedules");
            Class<?> value = (Class<?>) ((ParameterizedType) field.getGenericType()).getActualTypeArguments()[1];
            for (String component : new String[]{"transponderId", "dimension", "schedule", "currentStationId",
                    "entryIndex", "activeRouteId"}) {
                value.getDeclaredMethod(component);
            }
            AirshipStationRegistry.allStations().forEach(s -> s.stationPos());
            return null;
        } catch (Throwable t) {
            return t.toString();
        }
    }

    private static long duration(RouteSegment segment) {
        List<RoutePoint> points = segment.points();
        if (points.size() < 2) {
            return Leg.UNKNOWN;
        }
        return Math.max(0, points.get(points.size() - 1).tickOffset() - points.get(0).tickOffset());
    }

    /** Recorded point closest to the ship, searched forward from the last one so crossing or doubled-back routes don't jump. */
    private static int flownPoint(RouteSegment segment, Vec3 position, int from) {
        List<RoutePoint> points = segment.points();
        double[][] xyz = new double[points.size()][];
        for (int i = 0; i < points.size(); i++) {
            Vec3 p = points.get(i).position();
            xyz[i] = new double[]{p.x, p.y, p.z};
        }
        int nearest = EtaCalculator.nearestPointFrom(xyz, from, position.x, position.y, position.z);
        return nearest < 0 ? Math.min(from, points.size() - 1) : nearest;
    }

    private static long flownTicks(RouteSegment segment, int point) {
        List<RoutePoint> points = segment.points();
        return points.get(point).tickOffset() - points.get(0).tickOffset();
    }

    /** Forget all state, e.g. when the world is left (single player keeps the JVM running). */
    public static void reset() {
        PROGRESS.clear();
        disabled = false;
        activeSchedulesField = null;
        ACCESSORS.clear();
    }

    private static long waitTicks(AirshipScheduleEntry entry) {
        List<List<Long>> groups = new ArrayList<>();
        for (List<AirshipScheduleCondition> group : entry.conditionGroups()) {
            List<Long> times = new ArrayList<>();
            for (AirshipScheduleCondition condition : group) {
                times.add(conditionTicks(condition.waitCondition()));
            }
            groups.add(times);
        }
        if (groups.isEmpty()) {
            groups.add(List.of(conditionTicks(entry.waitCondition())));
        }
        return EtaCalculator.waitTicks(groups);
    }

    private static long conditionTicks(WaitCondition condition) {
        return switch (condition.type().name()) {
            case "NONE", "UNTIL_DOCKED" -> 0L;
            case "TIMED" -> Math.max(0, condition.durationTicks());
            default -> Leg.UNKNOWN;
        };
    }

    /** Name of the Automated Logistics station at this block, if it is one. */
    public static Optional<String> stationName(BlockEntity blockEntity) {
        if (disabled) {
            return Optional.empty();
        }
        try {
            if (blockEntity instanceof AirshipStationBlockEntity station) {
                return Optional.ofNullable(station.stationName()).filter(name -> !name.isBlank());
            }
        } catch (Throwable t) {
            disable(t);
        }
        return Optional.empty();
    }

    private static Map<?, ?> activeSchedules(AirshipScheduleExecutionService service) throws ReflectiveOperationException {
        if (activeSchedulesField == null) {
            Field field = AirshipScheduleExecutionService.class.getDeclaredField("activeSchedules");
            field.setAccessible(true);
            activeSchedulesField = field;
        }
        return (Map<?, ?>) activeSchedulesField.get(service);
    }

    private static Object read(Object record, String component) throws ReflectiveOperationException {
        Method method = ACCESSORS.get(component);
        if (method == null || method.getDeclaringClass() != record.getClass()) {
            method = record.getClass().getDeclaredMethod(component);
            method.setAccessible(true);
            ACCESSORS.put(component, method);
        }
        return method.invoke(record);
    }

    private static void disable(Throwable t) {
        if (!disabled) {
            disabled = true;
            LOGGER.warn("Airship Timetable: this version of Create Aeronautics: Automated Logistics is not supported, "
                    + "airship timetables are switched off. Please report this together with the versions you use.", t);
        }
    }
}
