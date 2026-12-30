package io.github.blaublue1303.airshiptimetable.client;

import com.mojang.blaze3d.platform.InputConstants;

import io.github.blaublue1303.airshiptimetable.AirshipTimetable;
import io.github.blaublue1303.airshiptimetable.net.Network;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

import org.lwjgl.glfw.GLFW;

/** Client side of the timetable menu: the key and the answers of the server. */
@Mod(value = AirshipTimetable.MOD_ID, dist = Dist.CLIENT)
public final class AirshipTimetableClient {
    private static final KeyMapping OPEN = new KeyMapping("key.airshiptimetable.menu", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.airshiptimetable");
    /** Whether the next answer of the server should open the menu (the key was pressed). */
    private static boolean wanted;

    public AirshipTimetableClient(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent event) -> event.register(OPEN));
        NeoForge.EVENT_BUS.addListener(AirshipTimetableClient::onTick);
        if (UiTest.enabled()) {
            NeoForge.EVENT_BUS.addListener(UiTest::onTick);
        }
        Network.clientHandler = AirshipTimetableClient::onBoard;
    }

    private static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        while (OPEN.consumeClick()) {
            if (minecraft.getConnection() != null && minecraft.getConnection().hasChannel(Network.RequestPayload.TYPE)) {
                wanted = true;
                PacketDistributor.sendToServer(new Network.RequestPayload());
            }
        }
    }

    private static void onBoard(Network.BoardPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof TimetableScreen screen) {
            screen.update(payload);
        } else if (payload.open() || (wanted && minecraft.screen == null)) {
            minecraft.setScreen(new TimetableScreen(payload));
        }
        wanted = false;
    }
}
