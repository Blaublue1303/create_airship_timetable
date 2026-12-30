package io.github.blaublue1303.airshiptimetable.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.simibubi.create.AllSoundEvents;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;

/**
 * Drawing in the look of Create's Stock Keeper, like in Big Create Auto Crafter: paper cards and the wooden panel of its
 * category editor. The texture is read from Create's jar, not copied into this mod.
 */
final class CreateUi {
    private static final ResourceLocation CATEGORIES =
            ResourceLocation.fromNamespaceAndPath("create", "textures/gui/stock_keeper_categories.png");

    static final int TEXT_CARD = 0x656565;
    static final int TEXT_DARK = 0x714A40;
    static final int TEXT_MUTED = 0xB59370;
    static final int TEXT_HEADER = 0x3D3C48;
    static final int TEXT_LIGHT = 0xF8F8EC;
    static final int TEXT_LIGHT_SHADOW = 0x4A2D31;
    static final int MARK = 0x8C5D4B;
    static final int NOW = 0x3E8E3E;
    static final int CARD_HEIGHT = 18;

    private CreateUi() {
    }

    /** A paper card like Create's category entries, tinted blue when selected and darker while hovered. */
    static void card(GuiGraphics graphics, int x, int y, int width, boolean selected, boolean hovered) {
        float shade = hovered ? 0.9F : 1F;
        if (selected) {
            RenderSystem.setShaderColor(0.80F * shade, 0.88F * shade, shade, 1F);
        } else {
            RenderSystem.setShaderColor(shade, shade, shade, 1F);
        }
        graphics.blit(CATEGORIES, x, y, 38, 159, 12, CARD_HEIGHT);
        graphics.blit(CATEGORIES, x + 12, y, width - 15, CARD_HEIGHT, 100, 159, 1, CARD_HEIGHT, 256, 256);
        graphics.blit(CATEGORIES, x + width - 3, y, 206, 159, 3, CARD_HEIGHT);
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
    }

    /** The string that ties a child card's ring to its parent card's ring. */
    static void thread(GuiGraphics graphics, int parentX, int parentY, int childX, int childY) {
        int x = parentX + 1;
        int top = parentY + 12;
        int y = childY + 8;
        graphics.fill(x, top, x + 2, y + 2, 0xFF000000 | TEXT_DARK);
        graphics.fill(x, top, x + 1, y + 1, 0xFF000000 | MARK);
        graphics.fill(x, y, childX, y + 2, 0xFF000000 | TEXT_DARK);
        graphics.fill(x, y, childX, y + 1, 0xFF000000 | MARK);
    }

    static String fit(Font font, String text, int width) {
        if (font.width(text) <= width) {
            return text;
        }
        return font.plainSubstrByWidth(text, Math.max(0, width - font.width("…"))) + "…";
    }

    static void lightText(GuiGraphics graphics, Font font, Component text, int x, int y) {
        graphics.drawString(font, text, x + 1, y + 1, TEXT_LIGHT_SHADOW, false);
        graphics.drawString(font, text, x, y, TEXT_LIGHT, false);
    }

    static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1F));
    }

    static void bell(boolean on) {
        Minecraft.getInstance().getSoundManager()
                .play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME.value(), on ? 1.3F : 0.8F));
    }

    static void scrollTick(float position) {
        Minecraft.getInstance().getSoundManager()
                .play(SimpleSoundInstance.forUI(AllSoundEvents.SCROLL_VALUE.getMainEvent(), 1.5F + 0.1F * position));
    }
}
