package io.github.blaublue1303.airshiptimetable.command;

import java.util.List;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;

import io.github.blaublue1303.airshiptimetable.Announcer;
import io.github.blaublue1303.airshiptimetable.TimetableData;
import io.github.blaublue1303.airshiptimetable.aal.AalBridge;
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
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /airships} lists every automated airship with its next stops,
 * {@code /airships at <station>} shows the next arrivals at a station ({@code *} as wildcard), {@code here} those at
 * the nearest station, {@code watch [station]} announces arrivals in chat until {@code unwatch}. Open to all players.
 */
public final class AirshipsCommand {
    
    private AirshipsCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("airships")
                .executes(AirshipsCommand::listShips)
                .then(Commands.literal("here").executes(AirshipsCommand::showHere))
                .then(Commands.literal("watch")
                        .executes(context -> watch(context, null))
                        .then(Commands.argument("station", StringArgumentType.greedyString())
                                .suggests((ctx, builder) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                        TimetableCache.stationNames().stream().toList(), builder))
                                .executes(context -> watch(context, StringArgumentType.getString(context, "station")))))
                .then(Commands.literal("unwatch").executes(AirshipsCommand::unwatch))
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
                line.append(Component.literal(arrival.stationName() + " ").withStyle(i == 0 ? ChatFormatting.AQUA : ChatFormatting.GRAY));
                line.append(EtaText.of(arrival).withStyle(ChatFormatting.GRAY));
            }
            source.sendSuccess(() -> line, false);
        }
        return ships.size();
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
            MutableComponent line = Component.literal(" " + arrival.stationName() + "  ").withStyle(ChatFormatting.AQUA)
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
        data.watches().put(player.getUUID(), watched);
        data.setDirty();
        Announcer.forget(player.getUUID());
        source.sendSuccess(() -> Component.translatable("airshiptimetable.watch.on", watched), false);
        return 1;
    }

    private static int unwatch(CommandContext<CommandSourceStack> context)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        TimetableData data = TimetableData.get(source.getServer());
        boolean removed = data.watches().remove(player.getUUID()) != null;
        data.setDirty();
        Announcer.forget(player.getUUID());
        source.sendSuccess(() -> Component.translatable(removed ? "airshiptimetable.watch.off" : "airshiptimetable.watch.none"), false);
        return removed ? 1 : 0;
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
