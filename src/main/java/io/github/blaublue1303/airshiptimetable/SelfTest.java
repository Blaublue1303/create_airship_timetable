package io.github.blaublue1303.airshiptimetable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import io.github.blaublue1303.airshiptimetable.aal.AalBridge;
import io.github.blaublue1303.airshiptimetable.timetable.EtaCalculator;
import io.github.blaublue1303.airshiptimetable.timetable.Leg;
import io.github.blaublue1303.airshiptimetable.timetable.ShipTimetable;
import io.github.blaublue1303.airshiptimetable.timetable.TimetableCache;

import net.minecraft.server.MinecraftServer;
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
                    "", "minecraft:overworld", List.of(), EtaCalculator.run(legs, 0, 0, true, 0, true))));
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

    private static String run(MinecraftServer server) {
        if (ModList.get().isLoaded("create_aeronautics_automated_logistics")) {
            // The bridge reads private fields of Automated Logistics; this proves the installed version still matches.
            AalBridge.collect(server);
            if (AalBridge.isDisabled()) {
                return "FAIL Automated Logistics bridge switched itself off";
            }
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
