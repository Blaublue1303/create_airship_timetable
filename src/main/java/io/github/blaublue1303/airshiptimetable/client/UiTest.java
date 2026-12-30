package io.github.blaublue1303.airshiptimetable.client;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.logging.LogUtils;

import io.github.blaublue1303.airshiptimetable.TimetableData;
import io.github.blaublue1303.airshiptimetable.timetable.EtaCalculator;
import io.github.blaublue1303.airshiptimetable.timetable.Leg;
import io.github.blaublue1303.airshiptimetable.timetable.ShipTimetable;
import io.github.blaublue1303.airshiptimetable.timetable.TimetableCache;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * CI check of the menu in a real client (system property {@code airshiptimetable.uitest=true}): creates a flat world,
 * puts made-up ships into the timetable, opens the menu with {@code /airships menu}, clicks through it, takes
 * screenshots and writes {@code airshiptimetable-uitest.txt}.
 */
final class UiTest {
    private static int step;
    private static int ticks;
    private static final List<String> RESULTS = new ArrayList<>();

    private UiTest() {
    }

    static boolean enabled() {
        return Boolean.getBoolean("airshiptimetable.uitest");
    }

    static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ticks++;
        try {
            run(mc);
        } catch (Throwable t) {
            LogUtils.getLogger().error("UI test failed", t);
            RESULTS.add("FAIL " + t);
            finish(mc);
        }
    }

    private static void run(Minecraft mc) {
        if (ticks > 20 * 90) {
            RESULTS.add("FAIL timeout in step " + step + ", screen " + mc.screen);
            finish(mc);
            return;
        }
        TimetableScreen screen = mc.screen instanceof TimetableScreen t ? t : null;
        switch (step) {
            case 0 -> {
                boolean menu = mc.screen instanceof TitleScreen || mc.screen instanceof AccessibilityOnboardingScreen;
                if (menu && mc.getOverlay() == null && ticks > 20) {
                    mc.getTutorial().setStep(TutorialSteps.NONE);
                    String name = "uitest-" + System.currentTimeMillis();
                    mc.createWorldOpenFlows().createFreshLevel(name,
                            new LevelSettings(name, GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(),
                                    WorldDataConfiguration.DEFAULT),
                            new WorldOptions(0L, false, false), access -> access.registryOrThrow(Registries.WORLD_PRESET)
                                    .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.screen);
                    next();
                }
            }
            case 1 -> {
                if (mc.player != null && mc.screen == null && mc.player.onGround() && ticks > 60) {
                    IntegratedServer server = mc.getSingleplayerServer();
                    server.execute(() -> {
                        TimetableCache.override(fakeShips());
                        server.getCommands().performPrefixedCommand(
                                server.getPlayerList().getPlayers().get(0).createCommandSourceStack(), "airships menu");
                    });
                    next();
                }
            }
            case 2 -> {
                if (screen != null && ticks > 30) {
                    check("ships listed", screen.rowsForTest().size() == 6);
                    shot(mc, "menu-ships");
                    check("ship opens", screen.clickForTest("Wolkenfrachter", false) && screen.rowsForTest().size() > 6);
                    next();
                }
            }
            case 3 -> {
                if (ticks > 30) {
                    shot(mc, "menu-ship-open");
                    screen.tabForTest(true);
                    check("station tab", screen.rowsForTest().stream().anyMatch(r -> r.title().equals("Hafen Nord")));
                    check("bell clicked", screen.clickForTest("Hafen Nord", true));
                    check("station opens", screen.clickForTest("Hafen Nord", false));
                    next();
                }
            }
            case 4 -> {
                if (ticks > 50) {
                    IntegratedServer server = mc.getSingleplayerServer();
                    check("server watches the station", TimetableData.get(server).watches().values().stream()
                            .anyMatch(list -> list.contains("Hafen Nord")));
                    check("bell rings in the menu", screen.rowsForTest().stream()
                            .anyMatch(r -> r.title().equals("Hafen Nord") && r.watched()));
                    shot(mc, "menu-stations");
                    next();
                }
            }
            case 5 -> {
                if (ticks > 20) {
                    finish(mc);
                }
            }
            default -> {
            }
        }
    }

    private static List<ShipTimetable> fakeShips() {
        return List.of(ship("Wolkenfrachter", 300, "Hafen Nord", "Bergwerk", "Dorf am See"),
                ship("Postschiff", 2400, "Dorf am See", "Hafen Nord"),
                ship("Erzbarke", 0, "Bergwerk", "Schmelzerei").asPaused());
    }

    private static ShipTimetable ship(String name, long firstFlight, String... stations) {
        List<Leg> legs = new ArrayList<>();
        for (String station : stations) {
            legs.add(new Leg(UUID.nameUUIDFromBytes(station.getBytes()), station, legs.isEmpty() ? firstFlight : 1800, 200));
        }
        return new ShipTimetable(UUID.nameUUIDFromBytes(name.getBytes()), name, "", "minecraft:overworld",
                EtaCalculator.arrivals(legs, 0, 0, firstFlight == 0, 0, true));
    }

    private static void check(String what, boolean ok) {
        RESULTS.add((ok ? "PASS " : "FAIL ") + what);
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), message -> {
        });
    }

    private static void next() {
        step++;
        ticks = 0;
    }

    private static void finish(Minecraft mc) {
        step = -1;
        RESULTS.add(RESULTS.stream().anyMatch(r -> r.startsWith("FAIL")) ? "RESULT FAIL" : "RESULT PASS");
        try {
            Files.write(Path.of(mc.gameDirectory.getPath(), "airshiptimetable-uitest.txt"), RESULTS);
        } catch (IOException e) {
            LogUtils.getLogger().error("UI test: could not write the result", e);
        }
        mc.stop();
    }
}
