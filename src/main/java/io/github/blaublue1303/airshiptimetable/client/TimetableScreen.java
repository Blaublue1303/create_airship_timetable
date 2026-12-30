package io.github.blaublue1303.airshiptimetable.client;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.lwjgl.glfw.GLFW;

import com.simibubi.create.content.trains.station.NoShadowFontWrapper;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.simibubi.create.foundation.gui.AllIcons;
import com.simibubi.create.foundation.gui.widget.IconButton;

import io.github.blaublue1303.airshiptimetable.AirshipTimetable;
import io.github.blaublue1303.airshiptimetable.net.Network;
import io.github.blaublue1303.airshiptimetable.timetable.Arrival;
import io.github.blaublue1303.airshiptimetable.timetable.EtaText;
import io.github.blaublue1303.airshiptimetable.timetable.Menu;
import io.github.blaublue1303.airshiptimetable.timetable.TimeFormat;

import net.createmod.catnip.animation.LerpedFloat;
import net.createmod.catnip.gui.AbstractSimiScreen;
import net.createmod.catnip.gui.element.GuiGameElement;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The timetable in the look of Create's Stock Keeper category editor: a tab for ships and one for stations, paper cards
 * that open into their stops, a search field, a bell per station for arrival messages and times that count down live.
 */
public class TimetableScreen extends AbstractSimiScreen {
    private static final String KEY = AirshipTimetable.MOD_ID + ".menu.";
    private static final int ROWS = 8;
    private static final int CARD_X = 7;
    private static final int CARD_WIDTH = 171;
    private static final int CHILD_INDENT = 10;
    private static final int ROW_STEP = 20;
    /** Height of the tabs and the search field above the list. */
    private static final int TOOLS = 44;

    private final LerpedFloat scroll = LerpedFloat.linear().startWithValue(0);
    private final Set<String> openShips = new HashSet<>();
    private final Set<String> openStations = new HashSet<>();
    private List<Menu.Row> rows = new ArrayList<>();
    private Menu.Data data;
    private boolean unsupported;
    private boolean stationTab;
    private int visibleRows;
    /** Client ticks since the data arrived, to count the times down. */
    private int age;
    private int ticks;
    private EditBox search;
    private String query = "";

    public TimetableScreen(Network.BoardPayload payload) {
        super(Component.translatable(KEY + "title"));
        data = payload.data();
        unsupported = payload.unsupported();
        if (!data.nearest().isEmpty()) {
            openStations.add(data.nearest());
        }
    }

    void update(Network.BoardPayload payload) {
        data = payload.data();
        unsupported = payload.unsupported();
        age = 0;
        rebuild();
    }

    @Override
    protected void init() {
        int row = AllGuiTextures.STOCK_KEEPER_CATEGORY.getHeight();
        int chrome = AllGuiTextures.STOCK_KEEPER_CATEGORY_HEADER.getHeight()
                + AllGuiTextures.STOCK_KEEPER_CATEGORY_FOOTER.getHeight();
        visibleRows = Mth.clamp((height - chrome - 20) / row, 4, ROWS);
        setWindowSize(AllGuiTextures.STOCK_KEEPER_CATEGORY.getWidth(), chrome + visibleRows * row);
        setWindowOffset(-20, 0);
        super.init();
        clearWidgets();

        search = new EditBox(new NoShadowFontWrapper(font), guiLeft + CARD_X + 14, listStart() - 17, CARD_WIDTH - 20, 10,
                Component.translatable(KEY + "search"));
        search.setBordered(false);
        search.setTextColor(CreateUi.TEXT_DARK);
        search.setMaxLength(32);
        search.setValue(query);
        search.setResponder(text -> {
            query = text;
            scroll.startWithValue(0);
            scroll.chase(0, 0.7, LerpedFloat.Chaser.EXP);
            rebuild();
        });
        addRenderableWidget(search);

        IconButton done = new IconButton(guiLeft + windowWidth - 25, guiTop + windowHeight - 25, AllIcons.I_CONFIRM);
        done.withCallback(this::onClose);
        addRenderableWidget(done);
        rebuild();
    }

    private void rebuild() {
        rows = stationTab ? Menu.stationRows(data, openStations, query) : Menu.shipRows(data, openShips, query);
        float target = Mth.clamp(scroll.getChaseTarget(), 0, maxScroll());
        scroll.chase(target, 0.7, LerpedFloat.Chaser.EXP);
    }

    @Override
    public void tick() {
        super.tick();
        scroll.tickChaser();
        age++;
        if (++ticks % 20 == 0) {
            PacketDistributor.sendToServer(new Network.RequestPayload());
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---- layout ----

    private int listStart() {
        return guiTop + AllGuiTextures.STOCK_KEEPER_CATEGORY_HEADER.getHeight() + TOOLS;
    }

    private int listEnd() {
        return guiTop + AllGuiTextures.STOCK_KEEPER_CATEGORY_HEADER.getHeight()
                + visibleRows * AllGuiTextures.STOCK_KEEPER_CATEGORY.getHeight();
    }

    private int maxScroll() {
        return Math.max(0, rows.size() * ROW_STEP + 4 - (listEnd() - listStart()));
    }

    private int cardX(Menu.Row row) {
        return guiLeft + CARD_X + (row.child() ? CHILD_INDENT : 0);
    }

    private int cardWidth(Menu.Row row) {
        return CARD_WIDTH - (row.child() ? CHILD_INDENT : 0);
    }

    private int cardY(int index, float partialTicks) {
        return listStart() + 2 + index * ROW_STEP - Math.round(scroll.getValue(partialTicks));
    }

    private int tabY() {
        return guiTop + AllGuiTextures.STOCK_KEEPER_CATEGORY_HEADER.getHeight() + 3;
    }

    private int tabX(boolean stations) {
        return guiLeft + CARD_X + (stations ? CARD_WIDTH / 2 + 1 : 0);
    }

    private int rowAt(double mouseX, double mouseY) {
        if (mouseY < listStart() || mouseY >= listEnd()) {
            return -1;
        }
        for (int i = 0; i < rows.size(); i++) {
            Menu.Row row = rows.get(i);
            int y = cardY(i, 0);
            if (mouseX >= cardX(row) && mouseX < cardX(row) + cardWidth(row) && mouseY >= y && mouseY < y + CreateUi.CARD_HEIGHT) {
                return i;
            }
        }
        return -1;
    }

    private boolean overBell(Menu.Row row, double mouseX) {
        return stationTab && !row.child() && mouseX >= cardX(row) + 10 && mouseX < cardX(row) + 30;
    }

    // ---- rendering ----

    @Override
    protected void renderWindow(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        int y = guiTop;
        AllGuiTextures.STOCK_KEEPER_CATEGORY_HEADER.render(graphics, guiLeft, y);
        y += AllGuiTextures.STOCK_KEEPER_CATEGORY_HEADER.getHeight();
        for (int i = 0; i < visibleRows; i++) {
            AllGuiTextures.STOCK_KEEPER_CATEGORY.render(graphics, guiLeft, y);
            y += AllGuiTextures.STOCK_KEEPER_CATEGORY.getHeight();
        }
        AllGuiTextures.STOCK_KEEPER_CATEGORY_FOOTER.render(graphics, guiLeft, y);
        AllGuiTextures.STOCK_KEEPER_CATEGORY_SAYS.render(graphics, guiLeft + windowWidth - 6, y + 7);
        graphics.drawString(font, title, guiLeft + (windowWidth - font.width(title)) / 2, guiTop + 4, CreateUi.TEXT_HEADER, false);
        graphics.drawString(font, Component.translatable(KEY + (stationTab ? "hint_stations" : "hint_ships")),
                guiLeft + 8, y + 12, 0x5A5A5A, false);

        renderTab(graphics, false, Component.translatable(KEY + "ships", data.ships().size()), mouseX, mouseY);
        renderTab(graphics, true, Component.translatable(KEY + "stations", data.stations().size()), mouseX, mouseY);
        CreateUi.card(graphics, guiLeft + CARD_X, listStart() - 21, CARD_WIDTH, false, false);
        if (query.isEmpty() && !search.isFocused()) {
            graphics.drawString(font, Component.translatable(KEY + "search"), search.getX(), search.getY(),
                    CreateUi.TEXT_MUTED, false);
        }

        graphics.enableScissor(guiLeft + 3, listStart(), guiLeft + windowWidth - 3, listEnd());
        if (rows.isEmpty()) {
            Component empty = Component.translatable(unsupported ? "airshiptimetable.command.unsupported"
                    : !query.isBlank() ? KEY + "no_match" : stationTab ? KEY + "no_stations" : KEY + "no_ships");
            int line = listStart() + 12;
            for (var text : font.split(empty, windowWidth - 30)) {
                graphics.drawString(font, text, guiLeft + (windowWidth - font.width(text)) / 2, line, CreateUi.TEXT_LIGHT, true);
                line += 10;
            }
        }
        int parentY = 0;
        int hovered = rowAt(mouseX, mouseY);
        for (int i = 0; i < rows.size(); i++) {
            Menu.Row row = rows.get(i);
            int cardY = cardY(i, partialTicks);
            if (!row.child()) {
                parentY = cardY;
            } else {
                CreateUi.thread(graphics, guiLeft + CARD_X, parentY, cardX(row), cardY);
            }
            if (cardY < listEnd() && cardY + CreateUi.CARD_HEIGHT > listStart()) {
                renderRow(graphics, row, cardY, i == hovered);
            }
        }
        graphics.disableScissor();
    }

    private void renderTab(GuiGraphics graphics, boolean stations, Component label, int mouseX, int mouseY) {
        int x = tabX(stations);
        int width = CARD_WIDTH / 2 - 1;
        boolean hovered = mouseX >= x && mouseX < x + width && mouseY >= tabY() && mouseY < tabY() + CreateUi.CARD_HEIGHT;
        CreateUi.card(graphics, x, tabY(), width, stationTab == stations, hovered);
        graphics.drawString(font, label, x + (width - font.width(label)) / 2 + 4, tabY() + 5,
                stationTab == stations ? CreateUi.TEXT_DARK : CreateUi.TEXT_CARD, false);
    }

    private void renderRow(GuiGraphics graphics, Menu.Row row, int y, boolean hovered) {
        int x = cardX(row);
        int width = cardWidth(row);
        CreateUi.card(graphics, x, y, width, row.marked() && stationTab, hovered);
        int textX = x + 14;
        if (!row.child()) {
            if (stationTab) {
                graphics.renderItem(new ItemStack(Items.BELL), x + 12, y + 1);
                if (row.watched()) {
                    // ringing: a green dot at the bell
                    graphics.pose().pushPose();
                    graphics.pose().translate(0, 0, 200);
                    graphics.fill(x + 24, y + 2, x + 29, y + 7, 0xFF000000 | CreateUi.TEXT_DARK);
                    graphics.fill(x + 25, y + 3, x + 28, y + 6, 0xFF000000 | CreateUi.NOW);
                    graphics.pose().popPose();
                } else {
                    // silent: paper over the bell
                    graphics.pose().pushPose();
                    graphics.pose().translate(0, 0, 200);
                    graphics.fill(x + 12, y + 1, x + 28, y + 17, 0xB0F8F8EC);
                    graphics.pose().popPose();
                }
            } else {
                graphics.renderItem(stationItem(), x + 12, y + 1);
            }
            textX = x + 32;
        }
        String time = row.arrival() == null ? "" : shortTime(row.arrival());
        int timeX = x + width - 6 - font.width(time);
        if (!time.isEmpty()) {
            boolean now = row.arrival().predictable() && etaNow(row.arrival()) < 200;
            graphics.drawString(font, time, timeX, y + 5, now ? CreateUi.NOW : CreateUi.TEXT_DARK, false);
        }
        if (row.marked() && !stationTab) {
            String paused = Component.translatable("airshiptimetable.command.paused").getString();
            timeX = x + width - 6 - font.width(paused);
            graphics.drawString(font, paused, timeX, y + 5, CreateUi.TEXT_MUTED, false);
        }
        graphics.drawString(font, CreateUi.fit(font, row.title(), timeX - textX - 4), textX, y + 5, CreateUi.TEXT_CARD, false);
    }

    private long etaNow(Arrival arrival) {
        return Math.max(0, arrival.etaTicks() - age);
    }

    /** "1:30", "~1:30" for learned times, "≥1:30" for the earliest possible one. */
    private String shortTime(Arrival arrival) {
        if (!arrival.predictable()) {
            return "?";
        }
        long eta = etaNow(arrival);
        if (eta < 200) {
            return Component.translatable("airshiptimetable.eta.now").getString();
        }
        return (arrival.earliest() ? "≥" : arrival.approximate() ? "~" : "") + TimeFormat.clock(eta);
    }

    private static ItemStack stationItem() {
        return new ItemStack(BuiltInRegistries.ITEM.get(AirshipTimetable.AIRSHIP_STATION));
    }

    @Override
    protected void renderWindowForeground(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        GuiGameElement.of(stationItem()).<GuiGameElement.GuiRenderBuilder>at(guiLeft + windowWidth + 12,
                guiTop + windowHeight - 39, -190).scale(3).render(graphics);
        int index = rowAt(mouseX, mouseY);
        if (index < 0) {
            return;
        }
        Menu.Row row = rows.get(index);
        List<Component> lines = new ArrayList<>();
        if (overBell(row, mouseX)) {
            lines.add(Component.translatable(KEY + (row.watched() ? "bell_on" : "bell_off")));
            lines.add(Component.translatable(KEY + "bell_click").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        } else {
            lines.add(Component.literal(row.title()));
            if (row.arrival() != null) {
                lines.add(EtaText.of(new Arrival(row.arrival().stationId(), row.arrival().stationName(),
                        row.arrival().predictable() ? etaNow(row.arrival()) : row.arrival().etaTicks(), row.arrival().earliest(),
                        row.arrival().nextStationName(), row.arrival().approximate())).withStyle(ChatFormatting.GRAY));
            }
            if (row.marked()) {
                lines.add(Component.translatable(stationTab ? KEY + "you_are_here" : "airshiptimetable.command.paused")
                        .withStyle(ChatFormatting.YELLOW));
            }
        }
        graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
    }

    // ---- input ----

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            for (boolean stations : new boolean[]{false, true}) {
                if (mouseX >= tabX(stations) && mouseX < tabX(stations) + CARD_WIDTH / 2 - 1 && mouseY >= tabY()
                        && mouseY < tabY() + CreateUi.CARD_HEIGHT) {
                    selectTab(stations);
                    return true;
                }
            }
            int index = rowAt(mouseX, mouseY);
            if (index >= 0) {
                clickRow(rows.get(index), overBell(rows.get(index), mouseX));
                return true;
            }
        }
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        if (search.isFocused() && !search.isMouseOver(mouseX, mouseY)) {
            search.setFocused(false);
            setFocused(null);
        }
        return handled;
    }

    private void selectTab(boolean stations) {
        CreateUi.click();
        stationTab = stations;
        scroll.startWithValue(0);
        scroll.chase(0, 0.7, LerpedFloat.Chaser.EXP);
        rebuild();
    }

    private void clickRow(Menu.Row row, boolean bell) {
        if (bell) {
            CreateUi.bell(!row.watched());
            PacketDistributor.sendToServer(new Network.ToggleWatchPayload(row.title()));
            return;
        }
        if (row.child()) {
            // jump from a ship's stop to that station, or from a station's ship to that ship
            CreateUi.click();
            String target = row.title();
            if (stationTab) {
                data.ships().stream().filter(s -> s.shipName().equals(target)).findFirst()
                        .ifPresent(s -> openShips.add(s.transponderId().toString()));
            } else {
                openStations.add(target);
            }
            search.setValue(target);
            selectTab(!stationTab);
            return;
        }
        CreateUi.click();
        Set<String> open = stationTab ? openStations : openShips;
        if (!open.remove(row.key())) {
            open.add(row.key());
        }
        rebuild();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        float old = scroll.getChaseTarget();
        float target = Mth.clamp(old - (float) scrollY * 16, 0, maxScroll());
        if (target != old) {
            scroll.chase(target, 0.7, LerpedFloat.Chaser.EXP);
            CreateUi.scrollTick(target / Math.max(1, maxScroll()));
        }
        return true;
    }

    // ---- used by the UI test ----

    /** Clicks the middle of the card with this title, or its bell. */
    boolean clickForTest(String title, boolean bell) {
        for (int i = 0; i < rows.size(); i++) {
            Menu.Row row = rows.get(i);
            if (row.title().equals(title)) {
                return mouseClicked(cardX(row) + (bell ? 18 : 80), cardY(i, 0) + 9, 0);
            }
        }
        return false;
    }

    void tabForTest(boolean stations) {
        mouseClicked(tabX(stations) + 20, tabY() + 9, 0);
    }

    List<Menu.Row> rowsForTest() {
        return rows;
    }
}
