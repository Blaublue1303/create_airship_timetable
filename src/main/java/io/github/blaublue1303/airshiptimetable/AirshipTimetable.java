package io.github.blaublue1303.airshiptimetable;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.registry.CreateRegistries;

import io.github.blaublue1303.airshiptimetable.command.AirshipsCommand;
import io.github.blaublue1303.airshiptimetable.display.AirshipDeparturesDisplaySource;
import io.github.blaublue1303.airshiptimetable.timetable.TimetableCache;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(AirshipTimetable.MOD_ID)
public final class AirshipTimetable {
    public static final String MOD_ID = "airshiptimetable";
    private static final Logger LOGGER = LogUtils.getLogger();

    /** The Automated Logistics station block the board source is attached to. */
    public static final ResourceLocation AIRSHIP_STATION =
            ResourceLocation.fromNamespaceAndPath("create_aeronautics_automated_logistics", "airship_station");

    private static final DeferredRegister<DisplaySource> DISPLAY_SOURCES =
            DeferredRegister.create(CreateRegistries.DISPLAY_SOURCE, MOD_ID);
    public static final DeferredHolder<DisplaySource, AirshipDeparturesDisplaySource> AIRSHIP_DEPARTURES =
            DISPLAY_SOURCES.register("airship_departures", AirshipDeparturesDisplaySource::new);

    private static int tickCounter;

    public AirshipTimetable(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        DISPLAY_SOURCES.register(modBus);
        modBus.addListener(AirshipTimetable::commonSetup);
        NeoForge.EVENT_BUS.addListener(AirshipTimetable::onServerTick);
        NeoForge.EVENT_BUS.addListener(AirshipTimetable::onServerStopped);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> AirshipsCommand.register(event.getDispatcher()));
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            Block station = BuiltInRegistries.BLOCK.get(AIRSHIP_STATION);
            if (station == Blocks.AIR) {
                LOGGER.warn("Airship Timetable: block {} not found, the departure board source is not available", AIRSHIP_STATION);
                return;
            }
            // Multi registry: Automated Logistics' own station summary stays available next to ours.
            DisplaySource.BY_BLOCK.add(station, AIRSHIP_DEPARTURES.get());
        });
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        SelfTest.tick(event.getServer());
        TimetableCache.tick();
        if (event.getServer().getTickCount() % 20 == 0) {
            Announcer.tick(event.getServer());
        }
        if (++tickCounter >= Math.max(TimetableCache.REFRESH_TICKS, Config.refreshTicks())) {
            tickCounter = 0;
            TimetableCache.refresh(event.getServer());
        }
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        TimetableCache.clear();
        Announcer.reset();
    }
}
