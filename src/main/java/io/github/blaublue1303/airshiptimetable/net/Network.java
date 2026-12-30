package io.github.blaublue1303.airshiptimetable.net;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import io.github.blaublue1303.airshiptimetable.AirshipTimetable;
import io.github.blaublue1303.airshiptimetable.timetable.Arrival;
import io.github.blaublue1303.airshiptimetable.timetable.Menu;
import io.github.blaublue1303.airshiptimetable.timetable.ShipRun;
import io.github.blaublue1303.airshiptimetable.timetable.ShipTimetable;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** The packets of the timetable menu. Optional, so joining never fails because of them. */
public final class Network {
    /** Set by the client; the server never calls it. */
    public static volatile Consumer<BoardPayload> clientHandler = payload -> {
    };

    private Network() {
    }

    /** Client asks for the timetable. */
    public record RequestPayload() implements CustomPacketPayload {
        public static final Type<RequestPayload> TYPE = type("request");
        public static final StreamCodec<RegistryFriendlyByteBuf, RequestPayload> CODEC = StreamCodec.unit(new RequestPayload());

        @Override
        public Type<RequestPayload> type() {
            return TYPE;
        }
    }

    /** Client clicked the bell of a station. */
    public record ToggleWatchPayload(String station) implements CustomPacketPayload {
        public static final Type<ToggleWatchPayload> TYPE = type("toggle_watch");
        public static final StreamCodec<RegistryFriendlyByteBuf, ToggleWatchPayload> CODEC = StreamCodec.of(
                (buf, payload) -> buf.writeUtf(payload.station), buf -> new ToggleWatchPayload(buf.readUtf()));

        @Override
        public Type<ToggleWatchPayload> type() {
            return TYPE;
        }
    }

    /**
     * @param open        open the menu; otherwise only an open menu is updated
     * @param unsupported Automated Logistics is not supported, the timetable is switched off
     */
    public record BoardPayload(boolean open, boolean unsupported, Menu.Data data) implements CustomPacketPayload {
        public static final Type<BoardPayload> TYPE = type("board");
        public static final StreamCodec<RegistryFriendlyByteBuf, BoardPayload> CODEC =
                StreamCodec.of((buf, payload) -> payload.write(buf), BoardPayload::read);

        private void write(FriendlyByteBuf buf) {
            buf.writeBoolean(open);
            buf.writeBoolean(unsupported);
            buf.writeCollection(data.ships(), (out, ship) -> {
                out.writeUUID(ship.transponderId());
                out.writeUtf(ship.shipName());
                out.writeUtf(ship.scheduleTitle() == null ? "" : ship.scheduleTitle());
                out.writeUtf(ship.dimension());
                out.writeBoolean(ship.paused());
                out.writeCollection(ship.arrivals(), (o, a) -> {
                    o.writeBoolean(a.stationId() != null);
                    if (a.stationId() != null) {
                        o.writeUUID(a.stationId());
                    }
                    o.writeUtf(a.stationName());
                    o.writeLong(a.etaTicks());
                    o.writeBoolean(a.earliest());
                    o.writeUtf(a.nextStationName());
                    o.writeBoolean(a.approximate());
                });
            });
            buf.writeCollection(data.stations(), FriendlyByteBuf::writeUtf);
            buf.writeCollection(data.watched(), FriendlyByteBuf::writeUtf);
            buf.writeUtf(data.nearest());
        }

        private static BoardPayload read(FriendlyByteBuf buf) {
            boolean open = buf.readBoolean();
            boolean unsupported = buf.readBoolean();
            List<ShipTimetable> ships = buf.readCollection(ArrayList::new, in -> {
                UUID id = in.readUUID();
                String name = in.readUtf();
                String title = in.readUtf();
                String dimension = in.readUtf();
                boolean paused = in.readBoolean();
                List<Arrival> arrivals = in.readCollection(ArrayList::new, i -> {
                    UUID station = i.readBoolean() ? i.readUUID() : null;
                    return new Arrival(station, i.readUtf(), i.readLong(), i.readBoolean(), i.readUtf(), i.readBoolean());
                });
                return new ShipTimetable(id, name, title, dimension, arrivals, ShipRun.EMPTY, paused);
            });
            List<String> stations = buf.readCollection(ArrayList::new, FriendlyByteBuf::readUtf);
            List<String> watched = buf.readCollection(ArrayList::new, FriendlyByteBuf::readUtf);
            return new BoardPayload(open, unsupported, new Menu.Data(ships, stations, watched, buf.readUtf()));
        }

        @Override
        public Type<BoardPayload> type() {
            return TYPE;
        }
    }

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String name) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(AirshipTimetable.MOD_ID, name));
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1").optional();
        registrar.playToServer(RequestPayload.TYPE, RequestPayload.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                MenuService.send(player, false);
            }
        });
        registrar.playToServer(ToggleWatchPayload.TYPE, ToggleWatchPayload.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                MenuService.toggleWatch(player, payload.station());
            }
        });
        registrar.playToClient(BoardPayload.TYPE, BoardPayload.CODEC,
                (payload, context) -> clientHandler.accept(payload));
    }

    static void send(ServerPlayer player, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }
}
