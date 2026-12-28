package io.github.blaublue1303.airshiptimetable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.simibubi.create.api.behaviour.display.DisplaySource;

import io.github.blaublue1303.airshiptimetable.aal.AalBridge;
import io.github.blaublue1303.airshiptimetable.timetable.EtaCalculator;
import io.github.blaublue1303.airshiptimetable.timetable.Leg;
import io.github.blaublue1303.airshiptimetable.timetable.ShipTimetable;
import io.github.blaublue1303.airshiptimetable.timetable.TimetableCache;

import net.minecraft.commands.CommandSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.fml.ModList;

/**
 * CI self test of the Railways Navigator integration (system property {@code airshiptimetable.selftest=true}).
 * Puts a made-up airship into the timetable, asks the installed Navigator for a route and writes the result to
 * {@code airshiptimetable-selftest.txt}, then stops the server.
 */
public final class SelfTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final boolean ENABLED = Boolean.getBoolean("airshiptimetable.selftest");
    public static final String FROM = "Luft Nord";
    public static final String TO = "Luft Sued";

    private static int ticks;

    private SelfTest() {
    }

    public static void tick(MinecraftServer server) {
        if (!ENABLED) {
            return;
        }
        ticks++;
        if (ticks == 1) {
            List<Leg> legs = List.of(
                    new Leg(UUID.nameUUIDFromBytes(FROM.getBytes()), FROM, 600, 100),
                    new Leg(UUID.nameUUIDFromBytes(TO.getBytes()), TO, 1200, 100));
            TimetableCache.override(List.of(new ShipTimetable(UUID.nameUUIDFromBytes("selftest".getBytes()), "Testschiff",
                    "", "minecraft:overworld", EtaCalculator.arrivals(legs, 0, 0, true, 0, true),
                    EtaCalculator.run(legs, 0, 0, true, 0, true))));
        }
        if (ticks == 100) {
            String result = run(server);
            LOGGER.info("Airship Timetable self test: {}", result);
            try {
                Files.writeString(Path.of("airshiptimetable-selftest.txt"), result + "\n");
            } catch (IOException e) {
                LOGGER.error("Airship Timetable self test: could not write result", e);
            }
            server.halt(false);
        }
    }

    /** Every station block that Automated Logistics has must offer the departure board. */
    private static String checkStationBlocks() {
        for (ResourceLocation id : AirshipTimetable.STATIONS) {
            Block station = BuiltInRegistries.BLOCK.get(id);
            if (station == Blocks.AIR) {
                LOGGER.info("Airship Timetable self test: no block {} in this version", id);
            } else if (!DisplaySource.BY_BLOCK.get(station).contains(AirshipTimetable.AIRSHIP_DEPARTURES.get())) {
                return "FAIL the departure board is not offered by " + id;
            }
        }
        return null;
    }

    /** Runs the chat commands against the made-up ship and reads what they answer. */
    private static String runCommands(MinecraftServer server) {
        StringBuilder chat = new StringBuilder();
        CommandSource reader = new CommandSource() {
            @Override
            public void sendSystemMessage(Component message) {
                chat.append(message.getString()).append('\n');
            }

            @Override
            public boolean acceptsSuccess() {
                return true;
            }

            @Override
            public boolean acceptsFailure() {
                return true;
            }

            @Override
            public boolean shouldInformAdmins() {
                return false;
            }
        };
        for (String command : new String[]{"airships", "airships ship Testschiff", "airships at " + TO, "airships here"}) {
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSource(reader), command);
        }
        LOGGER.info("Airship Timetable self test, chat:\n{}", chat);
        boolean ok = chat.toString().contains("Testschiff") && chat.toString().contains(TO);
        return ok ? null : "FAIL the /airships commands did not list the test ship: " + chat.toString().replace('\n', ' ');
    }

    private static String run(MinecraftServer server) {
        if (ModList.get().isLoaded("create_aeronautics_automated_logistics")) {
            // The bridge reads private fields of Automated Logistics; this proves the installed version still matches.
            AalBridge.collect(server, TimetableData.get(server).stays());
            String broken = AalBridge.verify();
            if (AalBridge.isDisabled() || broken != null) {
                return "FAIL Automated Logistics bridge does not match: " + broken;
            }
        }
        String boards = checkStationBlocks();
        if (boards != null) {
            return boards;
        }
        String commands = runCommands(server);
        if (commands != null) {
            return commands;
        }
        if (!ModList.get().isLoaded("createrailwaysnavigator")) {
            return "FAIL Railways Navigator not installed";
        }
        String[] checks = {"io.github.blaublue1303.airshiptimetable.compat.crn.NavigatorSelfTest"};
        StringBuilder out = new StringBuilder();
        for (String name : checks) {
            try {
                @SuppressWarnings("unchecked")
                Supplier<String> check = (Supplier<String>) Class.forName(name).getDeclaredConstructor().newInstance();
                String r = check.get();
                if (r != null) {
                    return r;
                }
            } catch (LinkageError | ReflectiveOperationException wrongVersion) {
                out.append(name.substring(name.lastIndexOf('.') + 1)).append(": ").append(wrongVersion).append("; ");
            }
        }
        return "FAIL no check matched the installed Navigator: " + out;
    }
}
