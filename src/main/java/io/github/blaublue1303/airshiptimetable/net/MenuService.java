package io.github.blaublue1303.airshiptimetable.net;

import java.util.ArrayList;
import java.util.List;

import io.github.blaublue1303.airshiptimetable.Announcer;
import io.github.blaublue1303.airshiptimetable.TimetableData;
import io.github.blaublue1303.airshiptimetable.aal.AalBridge;
import io.github.blaublue1303.airshiptimetable.timetable.Menu;
import io.github.blaublue1303.airshiptimetable.timetable.ShipTimetable;
import io.github.blaublue1303.airshiptimetable.timetable.Station;
import io.github.blaublue1303.airshiptimetable.timetable.StationFilter;
import io.github.blaublue1303.airshiptimetable.timetable.TimetableCache;

import net.minecraft.server.level.ServerPlayer;

/** Server side of the timetable menu. */
public final class MenuService {
    private MenuService() {
    }

    /** @return false if the player's game doesn't have the menu */
    public static boolean send(ServerPlayer player, boolean open) {
        if (!player.connection.hasChannel(Network.BoardPayload.TYPE)) {
            return false;
        }
        Network.send(player, new Network.BoardPayload(open, AalBridge.isDisabled(), data(player)));
        return true;
    }

    static Menu.Data data(ServerPlayer player) {
        List<ShipTimetable> ships = TimetableCache.ships();
        List<Station> here = AalBridge.stations(player.level().dimension());
        String nearest = Station.nearest(here, player.getX(), player.getY(), player.getZ()).map(Station::name).orElse("");
        List<String> stations = Menu.stationList(ships, here.stream().map(Station::name).toList(), nearest);
        return new Menu.Data(ships, stations, watched(player), nearest);
    }

    private static List<String> watched(ServerPlayer player) {
        return List.copyOf(TimetableData.get(player.server).watches().getOrDefault(player.getUUID(), List.of()));
    }

    /** Stops every watch that covers the station, or adds the station if there was none. */
    static void toggleWatch(ServerPlayer player, String station) {
        if (station.isBlank()) {
            return;
        }
        TimetableData data = TimetableData.get(player.server);
        List<String> stations = data.watches().computeIfAbsent(player.getUUID(), id -> new ArrayList<>());
        if (!stations.removeIf(filter -> StationFilter.of(filter).matches(station))
                && stations.size() < TimetableData.MAX_WATCHES) {
            stations.add(station);
        }
        if (stations.isEmpty()) {
            data.watches().remove(player.getUUID());
        }
        data.setDirty();
        Announcer.forget(player.getUUID());
        send(player, false);
    }
}
