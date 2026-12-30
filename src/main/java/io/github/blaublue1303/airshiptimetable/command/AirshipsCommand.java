package io.github.blaublue1303.airshiptimetable.command;

import java.util.ArrayList;
import java.util.List;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;

import io.github.blaublue1303.airshiptimetable.Announcer;
import io.github.blaublue1303.airshiptimetable.TimetableData;
import io.github.blaublue1303.airshiptimetable.aal.AalBridge;
import io.github.blaublue1303.airshiptimetable.net.MenuService;
import io.github.blaublue1303.airshiptimetable.timetable.Arrival;
import io.github.blaublue1303.airshiptimetable.timetable.BoardEntry;
import io.github.blaublue1303.airshiptimetable.timetable.EtaText;
import io.github.blaublue1303.airshiptimetable.timetable.ShipTimetable;
import io.github.blaublue1303.airshiptimetable.timetable.Station;
import io.github.blaublue1303.airshiptimetable.timetable.StationFilter;
import io.github.blaublue1303.airshiptimetable.timetable.TimetableCache;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /airships} lists every automated airship with its next stops,
 * {@code /airships at <station>} shows the next arrivals at a station ({@code *} as wildcard), {@code here} those at
 * the nearest station, {@code watch [station]} announces arrivals in chat (several stations possible,
 * listed by {@code watching}) until {@code unwatch [station]}. Open to all players.
 */
public final class AirshipsCommand {
    
    private AirshipsCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("airships")
                .executes(AirshipsCommand::listShips)
                .then(Commands.literal("menu").executes(AirshipsCommand::openMenu))
                .then(Commands.literal("here").executes(AirshipsCommand::showHere))
                .then(Commands.literal("watch")
                        .executes(context -> watch(context, null))
                        .then(Commands.argument("station", StringArgumentType.greedyString())
                                .suggests((ctx, builder) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                        TimetableCache.stationNames().stream().toList(), builder))
                                .executes(context -> watch(context, StringArgumentType.getString(context, "station")))))
                .then(Commands.literal("unwatch")
                        .executes(context -> unwatch(context, null))
                        .then(Commands.argument("station", StringArgumentType.greedyString())
                                .suggests((ctx, builder) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                        watched(ctx.getSource()), builder))
                                .executes(context -> unwatch(context, StringArgumentType.getString(context, "station")))))
                .then(Commands.literal("watching").executes(AirshipsCommand::watching))
                .then(Commands.literal("ship")
                        .then(Commands.argument("name", StringArgumentType.greedyString())
                                .suggests((ctx, builder) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                        TimetableCache.ships().stream().map(ShipTimetable::shipName).toList(), builder))
                                .executes(AirshipsCommand::showShip)))
                .then(Commands.literal("at")
                        .then(Commands.argument("station", StringArgumentType.greedyString())
                                .suggests((ctx, builder) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                        TimetableCache.stationNames().stream().toList(), builder))
                                .executes(AirshipsCommand::listStation))));
    }

    private static int listShips(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (!checkAvailable(source)) {
            return 0;
        }
        List<ShipTimetable> ships = TimetableCache.ships();
        if (ships.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("airshiptimetable.command.no_ships"), false);
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("airshiptimetable.command.ships_header", ships.size())
                .withStyle(ChatFormatting.GOLD), false);
        for (ShipTimetable ship : ships) {
            MutableComponent line = Component.literal(ship.shipName()).withStyle(ChatFormatting.WHITE);
            if (ship.paused()) {
                line.append(" ").append(Component.translatable("airshiptimetable.command.paused").withStyle(ChatFormatting.YELLOW));
            }
            List<Arrival> arrivals = ship.arrivals();
            for (int i = 0; i < Math.min(io.github.blaublue1303.airshiptimetable.Config.commandStops(), arrivals.size()); i++) {
                Arrival arrival = arrivals.get(i);
                line.append(Component.literal(i == 0 ? "  > " : ", ").withStyle(ChatFormatting.DARK_GRAY));
                line.append(stationLink(arrival.stationName()).append(" ")
                        .withStyle(i == 0 ? ChatFormatting.AQUA : ChatFormatting.GRAY));
                line.append(EtaText.of(arrival).withStyle(ChatFormatting.GRAY));
            }
            source.sendSuccess(() -> line, false);
        }
        if (source.getPlayer() != null) {
            source.sendSuccess(() -> Component.translatable("airshiptimetable.command.open_menu")
                    .withStyle(style -> style.withColor(ChatFormatting.GOLD).withUnderlined(true)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/airships menu"))), false);
        }
        return ships.size();
    }

    private static int openMenu(CommandContext<CommandSourceStack> context)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        if (!MenuService.send(source.getPlayerOrException(), true)) {
            source.sendFailure(Component.translatable("airshiptimetable.command.no_menu"));
            return 0;
        }
        return 1;
    }

    /** All upcoming stops of one ship (one full round at most), not just the first few. */
    private static int showShip(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (!checkAvailable(source)) {
            return 0;
        }
        String name = StringArgumentType.getString(context, "name");
        ShipTimetable ship = TimetableCache.ships().stream()
                .filter(s -> s.shipName().equalsIgnoreCase(name)).findFirst().orElse(null);
        if (ship == null) {
            source.sendFailure(Component.translatable("airshiptimetable.command.no_ship", name));
            return 0;
        }
        source.sendSuccess(() -> Component.literal(ship.shipName()).withStyle(ChatFormatting.GOLD), false);
        for (Arrival arrival : ship.arrivals()) {
            MutableComponent line = Component.literal(" ")
                    .append(stationLink(arrival.stationName()).withStyle(ChatFormatting.AQUA))
                    .append("  ")
                    .append(EtaText.of(arrival).withStyle(ChatFormatting.GRAY));
            source.sendSuccess(() -> line, false);
        }
        return ship.arrivals().size();
    }

    private static int listStation(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (!checkAvailable(source)) {
            return 0;
        }
        return showStation(source, StringArgumentType.getString(context, "station"));
    }

    /** Arrivals at the station closest to whoever runs the command. */
    private static int showHere(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (!checkAvailable(source)) {
            return 0;
        }
        Station station = nearest(source);
        if (station == null) {
            source.sendFailure(Component.translatable("airshiptimetable.command.no_station"));
            return 0;
        }
        return showStation(source, station.name());
    }

    private static Station nearest(CommandSourceStack source) {
        var position = source.getPosition();
        return Station.nearest(AalBridge.stations(source.getLevel().dimension()), position.x, position.y, position.z)
                .orElse(null);
    }

    /** {@code filter} null = the nearest station. */
    private static int watch(CommandContext<CommandSourceStack> context, String filter)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        if (!checkAvailable(source)) {
            return 0;
        }
        if (filter == null) {
            Station station = nearest(source);
            if (station == null) {
                source.sendFailure(Component.translatable("airshiptimetable.command.no_station"));
                return 0;
            }
            filter = station.name();
        }
        String watched = filter;
        TimetableData data = TimetableData.get(source.getServer());
        List<String> stations = data.watches().computeIfAbsent(player.getUUID(), id -> new ArrayList<>());
        if (stations.stream().noneMatch(watched::equalsIgnoreCase)) {
            if (stations.size() >= TimetableData.MAX_WATCHES) {
                source.sendFailure(Component.translatable("airshiptimetable.watch.full", TimetableData.MAX_WATCHES));
                return 0;
            }
            stations.add(watched);
            data.setDirty();
        }
        Announcer.forget(player.getUUID());
        source.sendSuccess(() -> Component.translatable("airshiptimetable.watch.on", watched), false);
        return 1;
    }

    /** {@code station} null = everything. */
    private static int unwatch(CommandContext<CommandSourceStack> context, String station)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        TimetableData data = TimetableData.get(source.getServer());
        List<String> stations = data.watches().get(player.getUUID());
        boolean removed = stations != null && (station == null || stations.removeIf(station::equalsIgnoreCase));
        if (removed && (station == null || stations.isEmpty())) {
            data.watches().remove(player.getUUID());
        }
        data.setDirty();
        Announcer.forget(player.getUUID());
        String key = !removed ? "airshiptimetable.watch.none"
                : station == null ? "airshiptimetable.watch.off" : "airshiptimetable.watch.removed";
        source.sendSuccess(() -> station == null || !removed ? Component.translatable(key)
                : Component.translatable(key, station), false);
        return removed ? 1 : 0;
    }

    private static int watching(CommandContext<CommandSourceStack> context)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        List<String> stations = watched(source);
        source.sendSuccess(() -> stations.isEmpty() ? Component.translatable("airshiptimetable.watch.none")
                : Component.translatable("airshiptimetable.watch.list", String.join(", ", stations)), false);
        return stations.size();
    }

    private static List<String> watched(CommandSourceStack source)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        return List.copyOf(TimetableData.get(source.getServer()).watches().getOrDefault(player.getUUID(), List.of()));
    }

    /** A station name that shows its arrivals when clicked. */
    private static MutableComponent stationLink(String name) {
        return Component.literal(name).withStyle(style -> style
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/airships at " + name)));
    }

    private static int showStation(CommandSourceStack source, String station) {
        List<BoardEntry> board = TimetableCache.board(null, StationFilter.of(station), 10);
        if (board.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("airshiptimetable.command.no_arrivals", station), false);
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("airshiptimetable.command.station_header", station)
                .withStyle(ChatFormatting.GOLD), false);
        for (BoardEntry entry : board) {
            MutableComponent line = EtaText.of(entry.arrival()).withStyle(ChatFormatting.AQUA)
                    .append(Component.literal("  " + entry.shipName()).withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(" @ " + entry.arrival().stationName()).withStyle(ChatFormatting.GRAY));
            if (!entry.arrival().nextStationName().isEmpty()) {
                line.append(Component.literal("  > " + entry.arrival().nextStationName()).withStyle(ChatFormatting.DARK_GRAY));
            }
            source.sendSuccess(() -> line, false);
        }
        return board.size();
    }

    private static boolean checkAvailable(CommandSourceStack source) {
        if (AalBridge.isDisabled()) {
            source.sendFailure(Component.translatable("airshiptimetable.command.unsupported"));
            return false;
        }
        return true;
    }
}
