package io.github.blaublue1303.airshiptimetable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import io.github.blaublue1303.airshiptimetable.timetable.ArrivalWatch;
import io.github.blaublue1303.airshiptimetable.timetable.BoardEntry;
import io.github.blaublue1303.airshiptimetable.timetable.EtaText;
import io.github.blaublue1303.airshiptimetable.timetable.StationFilter;
import io.github.blaublue1303.airshiptimetable.timetable.TimetableCache;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Tells players in chat when a ship is about to arrive at the station they watch ({@code /airships watch}). */
public final class Announcer {
    private static final Map<UUID, ArrivalWatch> STATE = new HashMap<>();

    private Announcer() {
    }

    /** Called once per second. */
    public static void tick(MinecraftServer server) {
        Map<UUID, String> watches = TimetableData.get(server).watches();
        STATE.keySet().removeIf(player -> !watches.containsKey(player) || server.getPlayerList().getPlayer(player) == null);
        for (Map.Entry<UUID, String> watch : watches.entrySet()) {
            ServerPlayer player = server.getPlayerList().getPlayer(watch.getKey());
            if (player == null) {
                continue;
            }
            ArrivalWatch state = STATE.computeIfAbsent(watch.getKey(), id -> new ArrivalWatch());
            var board = TimetableCache.board(null, StationFilter.of(watch.getValue()), Integer.MAX_VALUE);
            for (BoardEntry entry : state.due(board, Config.notifyLeadTicks())) {
                player.sendSystemMessage(Component.translatable("airshiptimetable.watch.arriving", entry.shipName(),
                        entry.arrival().stationName(), EtaText.of(entry.arrival())).withStyle(ChatFormatting.AQUA));
            }
        }
    }

    /** A new or removed watch starts from scratch. */
    public static void forget(UUID player) {
        STATE.remove(player);
    }

    public static void reset() {
        STATE.clear();
    }
}
